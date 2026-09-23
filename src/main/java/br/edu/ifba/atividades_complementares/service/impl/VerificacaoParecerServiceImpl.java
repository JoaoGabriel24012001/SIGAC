package br.edu.ifba.atividades_complementares.service.impl;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;
import br.edu.ifba.atividades_complementares.dto.response.ParecerSnapshot;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.service.VerificacaoParecerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificacaoParecerServiceImpl implements VerificacaoParecerService {

    private final SubmissaoRepository submissaoRepository;
    private final GeradorCodigoVerificacao gerador;

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    @Override
    @Transactional(readOnly = true)
    public Optional<ParecerResponse> verificar(String codigo, LocalDate dataEmissao) {
        if (codigo == null || codigo.isBlank() || dataEmissao == null) {
            return Optional.empty();
        }

        String normalizado = gerador.normalizar(codigo);
        if (normalizado.isBlank()) return Optional.empty();

        Optional<Submissao> encontrada =
                submissaoRepository.buscarPorCodigoVerificacao(normalizado);
        if (encontrada.isEmpty()) return Optional.empty();

        Submissao submissao = encontrada.get();

        // A data informada precisa bater com o dia da emissão
        if (submissao.getParecerEmitidoEm() == null
                || !submissao.getParecerEmitidoEm().toLocalDate().equals(dataEmissao)) {
            return Optional.empty();
        }

        String snapshot = submissao.getParecerSnapshot();
        if (snapshot == null || snapshot.isBlank()) {
            log.warn("Parecer {} tem código mas está sem cópia gravada.", normalizado);
            return Optional.empty();
        }

        try {
            ParecerSnapshot gravado = JSON_MAPPER.readValue(snapshot, ParecerSnapshot.class);
            return Optional.of(gravado.paraResponse(gerador.formatar(normalizado)));
        } catch (Exception ex) {
            log.error("Falha ao ler a cópia do parecer {}: {}", normalizado, ex.getMessage());
            return Optional.empty();
        }
    }
}
