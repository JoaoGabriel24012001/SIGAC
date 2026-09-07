package br.edu.ifba.atividades_complementares.model.enums;

public enum StatusNotificacao {

    PENDENTE("Aguardando envio"),
    ENVIADA("Enviada"),
    FALHOU("Falhou após as tentativas");

    private final String descricao;

    StatusNotificacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
