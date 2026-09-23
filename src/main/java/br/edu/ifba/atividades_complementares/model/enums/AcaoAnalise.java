package br.edu.ifba.atividades_complementares.model.enums;

/**
 * O que o avaliador decidiu sobre uma atividade.
 */
public enum AcaoAnalise {

    APROVAR(StatusRegistro.APROVADA, false),
    REJEITAR(StatusRegistro.REJEITADA, true),
    DEVOLVER(StatusRegistro.DEVOLVIDA, true);

    private final StatusRegistro statusResultante;
    private final boolean exigeJustificativa;

    AcaoAnalise(StatusRegistro statusResultante, boolean exigeJustificativa) {
        this.statusResultante = statusResultante;
        this.exigeJustificativa = exigeJustificativa;
    }

    public StatusRegistro getStatusResultante() {
        return statusResultante;
    }

    public boolean isExigeJustificativa() {
        return exigeJustificativa;
    }
}
