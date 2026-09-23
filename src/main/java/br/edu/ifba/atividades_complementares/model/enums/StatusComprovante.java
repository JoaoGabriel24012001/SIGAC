package br.edu.ifba.atividades_complementares.model.enums;

/**
 * Situação de um comprovante nas etapas de triagem.
 *
 *   PENDENTE        aguarda a pré-análise
 *   APROVADO        aceito na pré-análise, ou aprovado na conferência
 *   EM_CONFERENCIA  encaminhado pelo avaliador para o conferente decidir
 *   REJEITADO       recusado na conferência
 */
public enum StatusComprovante {

    PENDENTE("Aguardando pré-análise"),
    APROVADO("Aprovado"),
    EM_CONFERENCIA("Em conferência"),
    REJEITADO("Rejeitado");

    private final String descricao;

    StatusComprovante(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Ainda não houve decisão na pré-análise. */
    public boolean isPendente() {
        return this == PENDENTE;
    }

    /** Aguarda a decisão do conferente. */
    public boolean isAguardandoConferencia() {
        return this == EM_CONFERENCIA;
    }

    /**
     * O comprovante continua servindo de prova.
     * Só o rejeitado deixa de valer.
     */
    public boolean isValido() {
        return this != REJEITADO;
    }
}
