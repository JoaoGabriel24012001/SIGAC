package br.edu.ifba.atividades_complementares.dto.response;

import java.util.List;

/**
 * Submissão em triagem, com seus comprovantes agrupados por atividade.
 *
 * Serve às duas etapas: na pré-análise mostra todos os comprovantes; na
 * conferência, apenas os encaminhados.
 */
public record TriagemResponse(
        SubmissaoResponse submissao,
        String etapa,
        List<ComprovanteTriagemResponse> comprovantes,
        int totalPendentes,
        int totalAprovados,
        int totalEmConferencia,
        int totalRejeitados,
        List<String> pendenciasBarema,
        int horasComComprovacao,
        int categoriasComComprovacao,
        int horasExigidas,
        int minimoCategorias
) {
    public boolean isPreAnalise() {
        return "PRE_ANALISE".equals(etapa);
    }

    public boolean isConferencia() {
        return "EM_CONFERENCIA".equals(etapa);
    }

    public int getTotal() {
        return comprovantes.size();
    }

    public int getTotalDecididos() {
        return isPreAnalise()
                ? totalAprovados + totalEmConferencia
                : totalAprovados + totalRejeitados;
    }

    /** Na pré-análise, nada pode ficar pendente. */
    public boolean isPodeConcluirPreAnalise() {
        return totalPendentes == 0 && !comprovantes.isEmpty();
    }

    /** Na conferência, nada pode continuar aguardando decisão. */
    public boolean isPodeConcluirConferencia() {
        return totalEmConferencia == 0 && !comprovantes.isEmpty();
    }

    public int getPercentual() {
        if (comprovantes.isEmpty()) return 0;
        return getTotalDecididos() * 100 / comprovantes.size();
    }

    public boolean isBaremaAtendido() {
        return pendenciasBarema.isEmpty();
    }

    /**
     * Desfecho que a conclusão terá, para o usuário saber antes de agir.
     */
    public String getDesfechoPrevisto() {
        if (isPreAnalise()) {
            if (totalPendentes > 0) return "INDEFINIDO";
            return totalEmConferencia > 0 ? "CONFERENCIA" : "ANALISE";
        }
        if (totalEmConferencia > 0) return "INDEFINIDO";
        return isBaremaAtendido() ? "ANALISE" : "DEVOLVIDA";
    }
}
