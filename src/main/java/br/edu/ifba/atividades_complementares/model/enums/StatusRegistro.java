package br.edu.ifba.atividades_complementares.model.enums;

public enum StatusRegistro {

    PENDENTE("Pendente de análise"),
    APROVADA("Aprovada"),
    REJEITADA("Rejeitada");

    private final String descricao;

    StatusRegistro(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Registros que ocupam uma das utilizações previstas no barema. */
    public boolean contaParaLimite() {
        return this == PENDENTE || this == APROVADA;
    }
}
