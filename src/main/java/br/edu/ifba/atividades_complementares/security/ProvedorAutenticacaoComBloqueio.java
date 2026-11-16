package br.edu.ifba.atividades_complementares.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import lombok.extern.slf4j.Slf4j;

/**
 * Envolve o provedor de autenticação com o bloqueio temporário (RF03).
 *
 * Antes de conferir a senha, verifica se o identificador está bloqueado —
 * durante o bloqueio nem a senha correta é aceita, senão o bloqueio não
 * impediria a força bruta. Depois, conta a falha ou zera a contagem conforme
 * o resultado.
 *
 * A {@link LockedException} é o que a tela de login usa para exibir a
 * mensagem específica de conta bloqueada.
 */
@Slf4j
public class ProvedorAutenticacaoComBloqueio implements AuthenticationProvider {

    private static final String MENSAGEM = "Acesso temporariamente bloqueado.";

    private final AuthenticationProvider delegado;
    private final BloqueioLoginService bloqueio;
    private final TipoConta tipoConta;

    public ProvedorAutenticacaoComBloqueio(AuthenticationProvider delegado,
                                           BloqueioLoginService bloqueio,
                                           TipoConta tipoConta) {
        this.delegado = delegado;
        this.bloqueio = bloqueio;
        this.tipoConta = tipoConta;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String identificador = authentication.getName();

        if (bloqueio.minutosRestantes(tipoConta, identificador) > 0) {
            throw new LockedException(MENSAGEM);
        }

        Authentication resultado;
        try {
            resultado = delegado.authenticate(authentication);
        } catch (BadCredentialsException ex) {
            if (contarFalha(identificador)) {
                throw new LockedException(MENSAGEM, ex);
            }
            throw ex;
        }

        if (resultado != null && resultado.isAuthenticated()) {
            zerarContagem(identificador);
        }
        return resultado;
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return delegado.supports(authentication);
    }

    /** Uma falha ao gravar a contagem não pode mudar o resultado do login. */
    private boolean contarFalha(String identificador) {
        try {
            return bloqueio.registrarFalha(tipoConta, identificador);
        } catch (RuntimeException ex) {
            log.error("Não foi possível registrar a tentativa de login: {}", ex.getMessage());
            return false;
        }
    }

    private void zerarContagem(String identificador) {
        try {
            bloqueio.registrarSucesso(tipoConta, identificador);
        } catch (RuntimeException ex) {
            log.error("Não foi possível zerar as tentativas de login: {}", ex.getMessage());
        }
    }
}
