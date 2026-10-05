package br.edu.ifba.atividades_complementares.model.enums;

/**
 * O que o usuário decidiu sobre um comprovante.
 *
 * As ações disponíveis mudam conforme a etapa: na pré-análise cabe conferir
 * ou encaminhar para conferência; na conferência, conferir ou rejeitar.
 *
 * Só a rejeição exige motivo. Encaminhar para conferência é um pedido de
 * segunda opinião, nem sempre com uma objeção a formular — exigir texto ali
 * levaria o avaliador a escrever qualquer coisa para prosseguir. A rejeição
 * é diferente: dela depende a correção que o discente terá de fazer.
 */
public enum AcaoComprovante {

    CONFERIR(StatusComprovante.CONFERIDO, false),
    ENVIAR_CONFERENCIA(StatusComprovante.EM_CONFERENCIA, false),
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
        return this == CONFERIR || this == ENVIAR_CONFERENCIA;
    }

    /** Ações permitidas na conferência. */
    public boolean isDaConferencia() {
        return this == CONFERIR || this == REJEITAR;
    }
}
