package br.edu.ifba.atividades_complementares.exception;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Páginas de erro com o código HTTP correspondente.
 *
 * O tratamento genérico ({@code Exception}) também capturava as negações de
 * acesso das anotações {@code @PreAuthorize}, que apareciam como "erro
 * inesperado" com código 200. Agora a negação tem tratamento próprio e
 * devolve a página de acesso negado com o código 403 (RNF09).
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(NegocioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleNegocioException(NegocioException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/negocio";
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/nao-encontrado";
    }

    @ExceptionHandler(AcessoNegadoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAcessoNegado(AcessoNegadoException ex, Model model) {
        model.addAttribute("erro", ex.getMessage());
        return "error/acesso-negado";
    }

    /** Negação do Spring Security, inclusive a das anotações {@code @PreAuthorize}. */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAcessoNegadoSeguranca(AccessDeniedException ex) {
        return "error/acesso-negado";
    }

    /** Parâmetro de URL em formato inválido, como um identificador malformado. */
    @ExceptionHandler(TypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleParametroInvalido(TypeMismatchException ex, Model model) {
        model.addAttribute("erro", "O endereço acessado contém um valor inválido.");
        return "error/geral";
    }

    @ExceptionHandler(Exception.class)
    public String handleErroGeral(Exception ex, Model model, HttpServletResponse response) {
        // Exceções do Spring MVC trazem o próprio código (404, 405, 413...)
        HttpStatusCode status = (ex instanceof ErrorResponse er)
                ? er.getStatusCode()
                : HttpStatus.INTERNAL_SERVER_ERROR;
        response.setStatus(status.value());

        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            model.addAttribute("erro", "Página não encontrada.");
            return "error/nao-encontrado";
        }
        if (status.is5xxServerError()) {
            log.error("Erro inesperado: {}", ex.getMessage(), ex);
            model.addAttribute("erro", "Ocorreu um erro inesperado. Tente novamente mais tarde.");
        } else {
            model.addAttribute("erro", "Não foi possível atender à solicitação.");
        }
        return "error/geral";
    }
}
