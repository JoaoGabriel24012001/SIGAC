package br.edu.ifba.atividades_complementares.exception;

public class RecursoNaoEncontradoException extends NegocioException {

    public RecursoNaoEncontradoException(String recurso, String identificador) {
        super(recurso + " não encontrado(a) com identificador: " + identificador);
    }
}
