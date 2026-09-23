package br.edu.ifba.atividades_complementares.model.enums;

/**
 * O que o usuário decidiu sobre um comprovante.
 *
 * As ações disponíveis mudam conforme a etapa: na pré-análise cabe aprovar
 * ou encaminhar para conferência; na conferência, aprovar ou rejeitar.
 */
public enum AcaoComprovante {

    APROVAR(StatusComprovante.APROVADO, false),
    ENVIAR_CONFERENCIA(StatusComprovante.EM_CONFERENCIA, true),
    REJEITAR(StatusComprovante.REJEITADO, true);

    private final StatusComprovante statusResultante;
    private final boolean exigeObservacao;

    AcaoComprovante(StatusComprovante statusResultante, boolean exigeObservacao) {
        this.statusResultante = statusResultante;
        this.exigeObservacao = exigeObservacao;
    }

    public StatusComprovante getStatusResultante() {
        return statusResultante;
    }

    public boolean isExigeObservacao() {
        return exigeObservacao;
    }

    /** Ações permitidas na pré-análise. */
    public boolean isDaPreAnalise() {
        return this == APROVAR || this == ENVIAR_CONFERENCIA;
    }

    /** Ações permitidas na conferência. */
    public boolean isDaConferencia() {
        return this == APROVAR || this == REJEITAR;
    }
}
