package br.edu.ifba.atividades_complementares.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.request.FiltroBarema;
import br.edu.ifba.atividades_complementares.dto.response.BaremaListaResponse;
import br.edu.ifba.atividades_complementares.dto.response.BaremaResponse;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.exception.BaremaVinculadoException;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaVersaoRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BaremaServiceImpl implements BaremaService {

    static final String DESCRICAO_DADOS_GERAIS = "Dados gerais alterados";

    private final BaremaRepository baremaRepository;
    private final UsuarioRepository usuarioRepository;
    private final DiscenteRepository discenteRepository;
    private final BaremaVersaoRepository versaoRepository;
    private final BaremaVersaoService versaoService;
    private final Clock relogio;

    @Override
    @Transactional
    public BaremaResponse criar(BaremaRequest request, UUID usuarioLogadoId) {
        if (baremaRepository.existsByAnoPpc(request.anoPpc())) {
            throw new NegocioException("Já existe um barema cadastrado para o ano " + request.anoPpc() + ".");
        }

        String codImportacao = normalizarCodigo(request.codImportacao());
        validarCodigoUnico(codImportacao, null);

        Usuario usuario = usuarioRepository.findById(usuarioLogadoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", usuarioLogadoId.toString()));

        Barema barema = Barema.builder()
                .nome(request.nome())
                .anoPpc(request.anoPpc())
                .horasTotaisExigidas(request.horasTotaisExigidas())
                .minimoCategorias(request.minimoCategorias())
                .codImportacao(codImportacao)
                .usuario(usuario)
                .build();

        return BaremaResponse.de(baremaRepository.save(barema));
    }

    @Override
    @Transactional
    public BaremaResponse atualizar(UUID id, BaremaRequest request, UUID usuarioLogadoId,
                                    boolean alteracaoConfirmada) {
        Barema barema = buscar(id);

        // Se o ano mudou, valida unicidade
        if (!barema.getAnoPpc().equals(request.anoPpc())
                && baremaRepository.existsByAnoPpc(request.anoPpc())) {
            throw new NegocioException("Já existe um barema cadastrado para o ano " + request.anoPpc() + ".");
        }

        String codImportacao = normalizarCodigo(request.codImportacao());
        validarCodigoUnico(codImportacao, id);

        if (mesmosDados(barema, request, codImportacao)) {
            return BaremaResponse.de(barema);
        }

        // Barema em uso: as alterações valem para todos os discentes dele (RF12)
        UsoBarema uso = versaoService.uso(id);
        if (uso.isEmUso() && !alteracaoConfirmada) {
            throw new NegocioException(mensagemConfirmacao(uso));
        }

        BaremaSnapshot antes = versaoService.capturar(barema);

        barema.setNome(request.nome());
        barema.setAnoPpc(request.anoPpc());
        barema.setHorasTotaisExigidas(request.horasTotaisExigidas());
        barema.setMinimoCategorias(request.minimoCategorias());
        barema.setCodImportacao(codImportacao);
        Barema salvo = baremaRepository.save(barema);

        versaoService.registrar(salvo, antes, DESCRICAO_DADOS_GERAIS, usuarioLogadoId);
        return BaremaResponse.de(salvo);
    }

    @Override
    @Transactional(readOnly = true)
    public BaremaResponse buscarPorId(UUID id) {
        return BaremaResponse.de(buscar(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BaremaResponse> listarTodos() {
        return baremaRepository.findAllByOrderByAnoPpcDesc()
                .stream()
                .map(BaremaResponse::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BaremaListaResponse> listar(FiltroBarema filtro) {
        FiltroBarema f = filtro == null ? FiltroBarema.vazio() : filtro;
        Map<UUID, Long> discentes = contagem(discenteRepository.contarPorBarema());
        Map<UUID, Long> versoes = contagem(versaoRepository.versaoAtualPorBarema());

        return baremaRepository.findAllByOrderByAnoPpcDesc()
                .stream()
                .filter(f::aceita)
                .map(b -> BaremaListaResponse.de(
                        b,
                        discentes.getOrDefault(b.getId(), 0L),
                        versoes.containsKey(b.getId()) ? versoes.get(b.getId()).intValue() : null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Short> anosPpc() {
        return baremaRepository.findAllByOrderByAnoPpcDesc()
                .stream()
                .map(Barema::getAnoPpc)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UsoBarema uso(UUID id) {
        buscar(id);
        return versaoService.uso(id);
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        Barema barema = buscar(id);
        UsoBarema uso = versaoService.uso(id);

        if (!uso.isExcluivel()) {
            throw new BaremaVinculadoException(id, mensagemVinculado(barema, uso), barema.isAtivo());
        }

        try {
            baremaRepository.delete(barema);
            baremaRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            // Vínculo criado entre a verificação e a exclusão
            throw new BaremaVinculadoException(id,
                    "O barema \"" + barema.getNome() + "\" passou a ter vínculos e não pode ser excluído.",
                    barema.isAtivo());
        }
    }

    @Override
    @Transactional
    public String inativar(UUID id) {
        Barema barema = buscar(id);
        if (!barema.isAtivo()) {
            throw new NegocioException("O barema \"" + barema.getNome() + "\" já está inativo.");
        }
        barema.inativar(LocalDateTime.now(relogio));
        baremaRepository.save(barema);
        return barema.getNome();
    }

    @Override
    @Transactional
    public String reativar(UUID id) {
        Barema barema = buscar(id);
        if (barema.isAtivo()) {
            throw new NegocioException("O barema \"" + barema.getNome() + "\" já está ativo.");
        }
        barema.reativar();
        baremaRepository.save(barema);
        return barema.getNome();
    }

    // ────────────────────────────────────────────────────────────────────

    private Barema buscar(UUID id) {
        return baremaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", id.toString()));
    }

    private static boolean mesmosDados(Barema b, BaremaRequest r, String codImportacao) {
        return Objects.equals(b.getNome(), r.nome())
                && Objects.equals(b.getAnoPpc(), r.anoPpc())
                && Objects.equals(b.getHorasTotaisExigidas(), r.horasTotaisExigidas())
                && Objects.equals(b.getMinimoCategorias(), r.minimoCategorias())
                && Objects.equals(b.getCodImportacao(), codImportacao);
    }

    /** Texto do pedido de confirmação para alterar barema em uso (RF12). */
    static String mensagemConfirmacao(UsoBarema uso) {
        return "Este barema está atribuído a " + uso.discentesVinculados() + " discente(s), e a alteração "
                + "passa a valer para todos eles. Marque a confirmação para aplicá-la.";
    }

    private static String mensagemVinculado(Barema barema, UsoBarema uso) {
        StringBuilder sb = new StringBuilder("O barema \"").append(barema.getNome())
                .append("\" não pode ser excluído porque está vinculado a ");
        if (uso.discentesVinculados() > 0) {
            sb.append(uso.discentesVinculados()).append(" discente(s)");
            if (uso.atividadesRegistradas() > 0) sb.append(" e a ");
        }
        if (uso.atividadesRegistradas() > 0) {
            sb.append(uso.atividadesRegistradas()).append(" atividade(s) registrada(s)");
        }
        sb.append(". ");
        if (barema.isAtivo()) {
            sb.append("Você pode inativá-lo: ele deixa de ser oferecido para novos vínculos "
                    + "e continua valendo para quem já o utiliza.");
        } else {
            sb.append("Ele já está inativo e continua valendo apenas para quem já o utiliza.");
        }
        return sb.toString();
    }

    private static Map<UUID, Long> contagem(List<Object[]> linhas) {
        Map<UUID, Long> mapa = new HashMap<>();
        for (Object[] linha : linhas) {
            mapa.put((UUID) linha[0], ((Number) linha[1]).longValue());
        }
        return mapa;
    }

    /** Normaliza o código: trim e nulo se vazio (para não gravar string em branco). */
    private String normalizarCodigo(String cod) {
        if (cod == null) return null;
        String t = cod.trim();
        return t.isEmpty() ? null : t;
    }

    /**
     * Garante que o código de importação seja único entre baremas.
     * idAtual é ignorado na verificação (permite manter o próprio código ao editar).
     */
    private void validarCodigoUnico(String codImportacao, UUID idAtual) {
        if (codImportacao == null) return;
        baremaRepository.findByCodImportacao(codImportacao).ifPresent(existente -> {
            if (idAtual == null || !existente.getId().equals(idAtual)) {
                throw new NegocioException(
                        "Já existe um barema com este código de importação: \"" + codImportacao + "\"."
                );
            }
        });
    }
}
