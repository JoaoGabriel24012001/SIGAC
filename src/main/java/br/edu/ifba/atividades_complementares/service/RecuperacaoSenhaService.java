package br.edu.ifba.atividades_complementares.service;

public interface RecuperacaoSenhaService {

    /**
     * Gera um token e envia o link de redefinição.
     *
     * Não informa se o e-mail existe: o retorno é o mesmo em qualquer caso,
     * para que a tela não sirva como verificador de contas cadastradas.
     */
    void solicitar(String email);

    /** Verifica se o token pode ser usado, sem consumi-lo. */
    boolean tokenValido(String token);

    /** Redefine a senha e invalida o token. */
    void redefinir(String token, String novaSenha, String confirmacao);
}
