package br.edu.ifba.atividades_complementares.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.dto.response.VersaoBaremaResponse;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaVersao;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaVersaoRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class BaremaVersaoServiceImpl implements BaremaVersaoService {

    static final String DESCRICAO_INICIAL =
            "Regras em vigor antes da primeira alteração registrada";
    static final String DESCRICAO_LACUNA =
            "Regras em vigor antes desta alteração (mudanças anteriores sem registro)";

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final BaremaVersaoRepository versaoRepository;
    private final BaremaCategoriaRepository baremaCategoriaRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    private final DiscenteRepository discenteRepository;
    private final RegistroAtividadeRepository registroAtividadeRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional(readOnly = true)
    public UsoBarema uso(UUID baremaId) {
        return new UsoBarema(
                discenteRepository.countByBaremaId(baremaId),
                registroAtividadeRepository.countByBaremaId(baremaId),
                registroAtividadeRepository.existsByBaremaIdAndStatus(baremaId, StatusRegistro.APROVADA),
                versaoRepository.findTopByBaremaIdOrderByNumeroDesc(baremaId)
                        .map(BaremaVersao::getNumero)
                        .orElse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public BaremaSnapshot regrasAtuais(Barema barema) {
        return MontadorRegrasBarema.montar(
                barema,
                baremaCategoriaRepository.findByBaremaIdOrderByOrdemExibicaoAsc(barema.getId()),
                baremaTipoAtividadeRepository.buscarDoBaremaComDetalhes(barema.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public BaremaSnapshot capturar(Barema barema) {
        boolean versionado = registroAtividadeRepository
                .existsByBaremaIdAndStatus(barema.getId(), StatusRegistro.APROVADA);
        return versionado ? regrasAtuais(barema) : null;
    }

    @Override
    @Transactional
    public Optional<Integer> registrar(Barema barema, BaremaSnapshot antes, String descricao, UUID autorId) {
        if (antes == null) {
            return Optional.empty();
        }
        BaremaSnapshot depois = regrasAtuais(barema);
        if (antes.mesmasRegras(depois)) {
            return Optional.empty();
        }

        Optional<BaremaVersao> ultima = versaoRepository.findTopByBaremaIdOrderByNumeroDesc(barema.getId());
        int proxima;
        if (ultima.isEmpty()) {
            // Primeira alteração registrada: guarda também as regras que valiam até agora
            gravar(barema, 1, DESCRICAO_INICIAL, antes, null);
            proxima = 2;
        } else {
            proxima = ultima.get().getNumero() + 1;
            // Se algo mudou sem registro desde a última versão, o estado
            // anterior é guardado para não haver lacuna no histórico.
            if (!antes.mesmasRegras(ler(ultima.get().getSnapshot()))) {
                gravar(barema, proxima, DESCRICAO_LACUNA, antes, null);
                proxima++;
            }
        }

        gravar(barema, proxima, descricao, depois, autorId);
        log.info("Barema \"{}\": versão {} registrada ({}).", barema.getNome(), proxima, descricao);
        return Optional.of(proxima);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersaoBaremaResponse> historico(UUID baremaId) {
        List<BaremaVersao> versoes = versaoRepository.buscarHistorico(baremaId);
        List<VersaoBaremaResponse> resultado = new ArrayList<>();
        for (int i = 0; i < versoes.size(); i++) {
            BaremaVersao v = versoes.get(i);
            BaremaSnapshot regras = ler(v.getSnapshot());
            // A lista vem da mais recente para a mais antiga: a anterior é a próxima
            BaremaSnapshot anterior = (i + 1 < versoes.size()) ? ler(versoes.get(i + 1).getSnapshot()) : null;
            resultado.add(new VersaoBaremaResponse(
                    v.getNumero(),
                    v.getDescricao(),
                    v.getCriadoEm(),
                    v.getRegistradoPor() != null ? v.getRegistradoPor().getNome() : null,
                    i == 0,
                    ComparadorVersoesBarema.diferencas(anterior, regras),
                    regras));
        }
        return resultado;
    }

    private void gravar(Barema barema, int numero, String descricao, BaremaSnapshot regras, UUID autorId) {
        versaoRepository.save(BaremaVersao.builder()
                .barema(barema)
                .numero(numero)
                .descricao(descricao)
                .snapshot(JSON_MAPPER.writeValueAsString(regras))
                .registradoPor(autorId != null ? usuarioRepository.getReferenceById(autorId) : null)
                .build());
    }

    static BaremaSnapshot ler(String json) {
        return JSON_MAPPER.readValue(json, BaremaSnapshot.class);
    }
}
