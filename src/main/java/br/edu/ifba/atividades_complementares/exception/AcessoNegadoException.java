package br.edu.ifba.atividades_complementares.exception;

public class AcessoNegadoException extends NegocioException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }

    public AcessoNegadoException() {
        super("Você não tem permissão para acessar este recurso.");
    }
}
