package br.edu.ifba.atividades_complementares.exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NegocioException.class)
    public String handleNegocioException(NegocioException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/negocio";
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public String handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/nao-encontrado";
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public String handleAcessoNegado(AcessoNegadoException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/acesso-negado";
    }

    @ExceptionHandler(Exception.class)
    public String handleErroGeral(Exception ex, Model model) {
        model.addAttribute("erro", "Ocorreu um erro inesperado. Tente novamente mais tarde.");
        return "error/geral";
    }
}
