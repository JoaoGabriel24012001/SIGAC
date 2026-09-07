package br.edu.ifba.atividades_complementares.model.enums;

public enum StatusSubmissao {

    ENVIADA("Enviada"),
    EM_ANALISE("Em análise"),
    DEVOLVIDA("Devolvida para correção"),
    CONCLUIDA("Concluída");

    private final String descricao;

    StatusSubmissao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Uma submissão nesses estados impede o envio de uma nova. */
    public boolean isEmAberto() {
        return this == ENVIADA || this == EM_ANALISE;
    }
}
