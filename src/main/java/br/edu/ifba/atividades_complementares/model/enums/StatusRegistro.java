package br.edu.ifba.atividades_complementares.model.enums;

public enum StatusRegistro {

    PENDENTE("Pendente de análise"),
    APROVADA("Aprovada"),
    REJEITADA("Rejeitada"),
    DEVOLVIDA("Devolvida para correção");

    private final String descricao;

    StatusRegistro(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /**
     * Registros que ocupam uma das utilizações previstas no barema.
     * A devolvida continua ocupando: o discente vai corrigi-la, não descartá-la.
     */
    public boolean contaParaLimite() {
        return this == PENDENTE || this == APROVADA || this == DEVOLVIDA;
    }

    /** Situações em que o discente ainda pode alterar o registro. */
    public boolean permiteEdicao() {
        return this == PENDENTE || this == DEVOLVIDA;
    }

    /** Verdadeiro quando a coordenação já se pronunciou sobre o registro. */
    public boolean isAnalisado() {
        return this != PENDENTE;
    }
}
