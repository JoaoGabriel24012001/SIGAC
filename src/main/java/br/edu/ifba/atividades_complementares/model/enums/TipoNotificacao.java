package br.edu.ifba.atividades_complementares.model.enums;

public enum TipoNotificacao {

    SUBMISSAO_ENVIADA("Nova submissão de atividades complementares"),
    VALIDACAO_CONCLUIDA("Sua submissão foi analisada"),
    ATIVIDADE_DEVOLVIDA("Atividade devolvida para correção"),
    RECUPERACAO_SENHA("Redefinição de senha");

    private final String assunto;

    TipoNotificacao(String assunto) {
        this.assunto = assunto;
    }

    public String getAssunto() {
        return assunto;
    }
}
