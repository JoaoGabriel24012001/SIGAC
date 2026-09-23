package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Submissao;

public record SubmissaoResponse(
        UUID id,
        UUID discenteId,
        String discenteNome,
        String discenteMatricula,
        String baremaNome,
        String status,
        String statusDescricao,
        boolean emAberto,
        int horasNoEnvio,
        int categoriasNoEnvio,
        int totalAtividades,
        String observacao,
        String preAnalisePorNome,
        String conferenciaPorNome,
        String analisadoPorNome,
        LocalDateTime analisadoEm,
        LocalDateTime parecerEmitidoEm,
        LocalDateTime enviadaEm
) {
    public static SubmissaoResponse de(Submissao s) {
        var d = s.getDiscente();
        return new SubmissaoResponse(
                s.getId(),
                d.getId(),
                d.getNome(),
                d.getMatricula(),
                d.getBarema() != null ? d.getBarema().getNome() : null,
                s.getStatus().name(),
                s.getStatus().getDescricao(),
                s.getStatus().isEmAberto(),
                s.getHorasNoEnvio(),
                s.getCategoriasNoEnvio(),
                s.getTotalAtividades(),
                s.getObservacao(),
                s.getPreAnalisePor() != null ? s.getPreAnalisePor().getNome() : null,
                s.getConferenciaPor() != null ? s.getConferenciaPor().getNome() : null,
                s.getAnalisadoPor() != null ? s.getAnalisadoPor().getNome() : null,
                s.getAnalisadoEm(),
                s.getParecerEmitidoEm(),
                s.getCriadoEm()
        );
    }

    public boolean isPreAnalise() {
        return "PRE_ANALISE".equals(status);
    }

    public boolean isConferencia() {
        return "EM_CONFERENCIA".equals(status);
    }

    /** Etapas de triagem dos comprovantes, atendidas pela tela de triagem. */
    public boolean isEmTriagem() {
        return isPreAnalise() || isConferencia();
    }

    /** A análise de mérito pode receber decisões. */
    public boolean isAnalisavel() {
        return "EM_ANALISE".equals(status);
    }

    public boolean isEncerrada() {
        return "DEVOLVIDA".equals(status) || "CONCLUIDA".equals(status);
    }

    public boolean isTemParecer() {
        return parecerEmitidoEm != null;
    }

    /** Qual tela atende esta submissão. */
    public String getDestino() {
        return isEmTriagem() ? "triagem" : "analise";
    }

    /** Rótulo do botão na relação de submissões. */
    public String getAcaoRotulo() {
        if (isPreAnalise()) return "Pré-analisar";
        if (isConferencia()) return "Conferir";
        if (isAnalisavel()) return "Analisar";
        return "Consultar";
    }
}
