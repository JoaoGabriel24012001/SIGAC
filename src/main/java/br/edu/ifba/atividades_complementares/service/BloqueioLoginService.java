package br.edu.ifba.atividades_complementares.service;

import java.util.Set;

import br.edu.ifba.atividades_complementares.model.enums.TipoConta;

/**
 * Bloqueio temporário do acesso após tentativas sucessivas de autenticação
 * sem sucesso (RF03), para dificultar a descoberta de senhas por força bruta.
 */
public interface BloqueioLoginService {

    /**
     * Minutos que faltam para o bloqueio do identificador terminar.
     * Zero quando o acesso não está bloqueado.
     */
    long minutosRestantes(TipoConta tipo, String identificador);

    /**
     * Conta uma tentativa malsucedida.
     *
     * @return verdadeiro quando esta tentativa atingiu o limite e bloqueou o acesso
     */
    boolean registrarFalha(TipoConta tipo, String identificador);

    /** Zera a contagem após uma autenticação bem-sucedida. */
    void registrarSucesso(TipoConta tipo, String identificador);

    /**
     * Remove o bloqueio e a contagem do identificador. Usado quando a senha
     * é redefinida e quando a coordenação libera o acesso manualmente.
     *
     * @return verdadeiro se havia algo a remover
     */
    boolean liberar(TipoConta tipo, String identificador);

    /** E-mails (em minúsculas) com bloqueio em vigor para o tipo de conta. */
    Set<String> identificadoresBloqueados(TipoConta tipo);

    /** Apaga registros antigos, que já não influenciam a contagem. */
    int removerAntigos();

    /** Duração do bloqueio, para as mensagens exibidas ao usuário. */
    int duracaoBloqueioMinutos();
}
