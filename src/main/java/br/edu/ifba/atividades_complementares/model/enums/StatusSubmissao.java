package br.edu.ifba.atividades_complementares.model.enums;

/**
 * Etapas percorridas por uma submissão.
 *
 *   PRE_ANALISE      um avaliador confere os comprovantes
 *   EM_CONFERENCIA   um conferente decide sobre os comprovantes encaminhados
 *   EM_ANALISE       a comissão avalia o mérito das atividades
 *   DEVOLVIDA        voltou ao discente para correção
 *   CONCLUIDA        encerrada, com parecer emitido
 */
public enum StatusSubmissao {

    PRE_ANALISE("Em pré-análise"),
    EM_CONFERENCIA("Em conferência"),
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

    /**
     * Uma submissão nesses estados impede o envio de outra e bloqueia a
     * edição das atividades pelo discente.
     */
    public boolean isEmAberto() {
        return this == PRE_ANALISE || this == EM_CONFERENCIA || this == EM_ANALISE;
    }

    /** Etapas de triagem dos comprovantes, antes da análise de mérito. */
    public boolean isTriagem() {
        return this == PRE_ANALISE || this == EM_CONFERENCIA;
    }

    /** A submissão já foi encerrada. */
    public boolean isEncerrada() {
        return this == DEVOLVIDA || this == CONCLUIDA;
    }
}
