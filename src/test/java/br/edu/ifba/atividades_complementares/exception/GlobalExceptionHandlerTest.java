package br.edu.ifba.atividades_complementares.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Method;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletResponse;

@DisplayName("GlobalExceptionHandler — páginas de erro com o código HTTP correto (RNF09)")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    /** Código declarado em {@code @ResponseStatus} no método que trata a exceção. */
    private static HttpStatus statusDeclarado(String metodo, Class<?> excecao) {
        for (Method m : GlobalExceptionHandler.class.getMethods()) {
            if (m.getName().equals(metodo) && m.getParameterTypes()[0] == excecao) {
                return m.getAnnotation(ResponseStatus.class).value();
            }
        }
        throw new AssertionError("Método não encontrado: " + metodo);
    }

    @Test
    @DisplayName("negação de acesso do @PreAuthorize vira página de acesso negado com 403")
    void acessoNegado() {
        String visao = handler.handleAcessoNegadoSeguranca(
                new AuthorizationDeniedException("Access Denied"));

        assertEquals("error/acesso-negado", visao);
        assertEquals(HttpStatus.FORBIDDEN, statusDeclarado("handleAcessoNegadoSeguranca", AccessDeniedException.class));
    }

    @Test
    @DisplayName("regra de negócio, recurso inexistente e acesso negado da aplicação têm códigos próprios")
    void codigosDasExcecoesDaAplicacao() {
        assertEquals(HttpStatus.BAD_REQUEST, statusDeclarado("handleNegocioException", NegocioException.class));
        assertEquals(HttpStatus.NOT_FOUND,
                statusDeclarado("handleRecursoNaoEncontrado", RecursoNaoEncontradoException.class));
        assertEquals(HttpStatus.FORBIDDEN, statusDeclarado("handleAcessoNegado", AcessoNegadoException.class));

        var model = new ExtendedModelMap();
        assertEquals("error/nao-encontrado",
                handler.handleRecursoNaoEncontrado(new RecursoNaoEncontradoException("Barema", "x"), model));
        assertEquals("error/negocio", handler.handleNegocioException(new NegocioException("regra"), model));
        assertEquals("regra", model.get("erro"));
    }

    @Test
    @DisplayName("erro inesperado responde 500 com mensagem genérica")
    void erroInesperado() {
        HttpServletResponse resposta = mock(HttpServletResponse.class);
        var model = new ExtendedModelMap();

        String visao = handler.handleErroGeral(new IllegalStateException("detalhe interno"), model, resposta);

        assertEquals("error/geral", visao);
        verify(resposta).setStatus(500);
        assertEquals("Ocorreu um erro inesperado. Tente novamente mais tarde.", model.get("erro"));
    }

    @Test
    @DisplayName("exceções do Spring MVC mantêm o próprio código (404, 405)")
    void codigosDoSpring() {
        HttpServletResponse resposta = mock(HttpServletResponse.class);
        var model = new ExtendedModelMap();

        assertEquals("error/nao-encontrado",
                handler.handleErroGeral(new ResponseStatusException(HttpStatus.NOT_FOUND), model, resposta));
        verify(resposta).setStatus(404);

        assertEquals("error/geral",
                handler.handleErroGeral(new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED), model, resposta));
        verify(resposta).setStatus(405);
    }
}
