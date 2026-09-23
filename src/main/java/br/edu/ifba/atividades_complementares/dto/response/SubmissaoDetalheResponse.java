package br.edu.ifba.atividades_complementares.dto.response;

import java.util.List;

/**
 * Submissão com suas atividades e os participantes da análise.
 *
 * As horas exibidas são as APROVADAS, já limitadas ao teto de cada categoria
 * — a mesma conta que decide se o parecer pode ser emitido.
 */
public record SubmissaoDetalheResponse(
        SubmissaoResponse submissao,
        List<RegistroAnaliseResponse> registros,
        List<ParticipanteAnaliseResponse> participantes,
        int totalPendentes,
        int totalAprovadas,
        int totalRejeitadas,
        int totalDevolvidas,
        int horasAprovadas,
        int categoriasPontuadas,
        int horasExigidas,
        int minimoCategorias,
        List<String> pendenciasBarema,
        boolean minhaAnaliseConcluida,
        boolean todosAssinaram
) {
    /** Nenhuma atividade sem decisão. */
    public boolean isTudoAnalisado() {
        return totalPendentes == 0 && !registros.isEmpty();
    }

    public int getTotalAnalisadas() {
        return totalAprovadas + totalRejeitadas + totalDevolvidas;
    }

    public int getPercentualAnalisado() {
        if (registros.isEmpty()) return 0;
        return getTotalAnalisadas() * 100 / registros.size();
    }

    /** Avaliadores que ainda não concluíram nem foram dispensados. */
    public List<ParticipanteAnaliseResponse> getPendentes() {
        return participantes.stream().filter(ParticipanteAnaliseResponse::isPendente).toList();
    }

    public int getTotalConcluiram() {
        return (int) participantes.stream()
                .filter(p -> p.isConcluida() || p.isDispensado()).count();
    }

    /** O barema fecha com o que foi aprovado. */
    public boolean isBaremaAtendido() {
        return pendenciasBarema.isEmpty();
    }

    public boolean isPodeConcluirMinhaAnalise() {
        return isTudoAnalisado() && !minhaAnaliseConcluida;
    }

    /**
     * O encerramento só é oferecido depois que todos assinaram — é um ato
     * separado, para que o último a assinar ainda possa rever decisões.
     */
    public boolean isPodeConcluirAvaliacaoFinal() {
        return todosAssinaram && isTudoAnalisado();
    }

    public int getFaltamAssinar() {
        return getPendentes().size();
    }

    /** Desfecho que o encerramento terá, para o avaliador saber de antemão. */
    public String getDesfechoPrevisto() {
        if (!isTudoAnalisado()) return "INDEFINIDO";
        if (totalDevolvidas > 0) return "DEVOLVIDA";
        if (!isBaremaAtendido()) return "INSUFICIENTE";
        return "CONCLUIDA";
    }

    public int getPercentualHoras() {
        if (horasExigidas <= 0) return 0;
        return Math.min(100, horasAprovadas * 100 / horasExigidas);
    }
}
