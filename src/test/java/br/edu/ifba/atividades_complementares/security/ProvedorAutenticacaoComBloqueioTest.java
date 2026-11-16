package br.edu.ifba.atividades_complementares.security;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProvedorAutenticacaoComBloqueio — login com bloqueio temporário (RF03)")
class ProvedorAutenticacaoComBloqueioTest {

    private static final String EMAIL = "ana@teste.invalid";

    @Mock
    private AuthenticationProvider delegado;

    @Mock
    private BloqueioLoginService bloqueio;

    private ProvedorAutenticacaoComBloqueio provedor;
    private Authentication pedido;

    @BeforeEach
    void preparar() {
        provedor = new ProvedorAutenticacaoComBloqueio(delegado, bloqueio, TipoConta.DISCENTE);
        pedido = UsernamePasswordAuthenticationToken.unauthenticated(EMAIL, "senha");
    }

    @Test
    @DisplayName("acesso bloqueado é recusado sem conferir a senha")
    void bloqueadoNaoConfereSenha() {
        when(bloqueio.minutosRestantes(TipoConta.DISCENTE, EMAIL)).thenReturn(12L);

        assertThrows(LockedException.class, () -> provedor.authenticate(pedido));
        verifyNoInteractions(delegado);
    }

    @Test
    @DisplayName("senha errada conta a falha e mantém a mensagem genérica")
    void senhaErrada() {
        when(delegado.authenticate(pedido)).thenThrow(new BadCredentialsException("credenciais"));
        when(bloqueio.registrarFalha(TipoConta.DISCENTE, EMAIL)).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> provedor.authenticate(pedido));
        verify(bloqueio).registrarFalha(TipoConta.DISCENTE, EMAIL);
    }

    @Test
    @DisplayName("a falha que atinge o limite já responde como bloqueio")
    void falhaQueBloqueia() {
        when(delegado.authenticate(pedido)).thenThrow(new BadCredentialsException("credenciais"));
        when(bloqueio.registrarFalha(TipoConta.DISCENTE, EMAIL)).thenReturn(true);

        assertThrows(LockedException.class, () -> provedor.authenticate(pedido));
    }

    @Test
    @DisplayName("login bem-sucedido zera a contagem")
    void sucesso() {
        Authentication autenticado = UsernamePasswordAuthenticationToken.authenticated(
                EMAIL, null, List.of(new SimpleGrantedAuthority("ROLE_DISCENTE")));
        when(delegado.authenticate(pedido)).thenReturn(autenticado);

        assertSame(autenticado, provedor.authenticate(pedido));
        verify(bloqueio).registrarSucesso(TipoConta.DISCENTE, EMAIL);
        verify(bloqueio, never()).registrarFalha(any(), any());
    }

    @Test
    @DisplayName("uma falha ao gravar a contagem não muda o resultado do login")
    void falhaAoGravar() {
        when(delegado.authenticate(pedido)).thenThrow(new BadCredentialsException("credenciais"));
        when(bloqueio.registrarFalha(TipoConta.DISCENTE, EMAIL)).thenThrow(new IllegalStateException("banco fora"));

        assertThrows(BadCredentialsException.class, () -> provedor.authenticate(pedido));
    }

    @Test
    @DisplayName("outros motivos de recusa (conta desativada) não contam como tentativa")
    void outrasRecusas() {
        when(delegado.authenticate(pedido)).thenThrow(new DisabledException("desativada"));

        assertThrows(DisabledException.class, () -> provedor.authenticate(pedido));
        verify(bloqueio, never()).registrarFalha(any(), any());
    }

    @Test
    @DisplayName("aceita os mesmos tipos de pedido que o provedor original")
    void suporta() {
        when(delegado.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);

        org.junit.jupiter.api.Assertions.assertTrue(provedor.supports(UsernamePasswordAuthenticationToken.class));
        AuthenticationProvider outro = mock(AuthenticationProvider.class);
        org.junit.jupiter.api.Assertions.assertFalse(
                new ProvedorAutenticacaoComBloqueio(outro, bloqueio, TipoConta.USUARIO)
                        .supports(UsernamePasswordAuthenticationToken.class));
    }
}
