package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static br.edu.ifba.atividades_complementares.Fabrica.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.TokenRecuperacao;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.TokenRecuperacaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import br.edu.ifba.atividades_complementares.service.EnviadorEmail;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecuperacaoSenhaService — redefinição de senha pelo link enviado")
class RecuperacaoSenhaServiceImplTest {

    private static final String SENHA = "NovaSenha#2026";

    @Mock private TokenRecuperacaoRepository tokenRepository;
    @Mock private DiscenteRepository discenteRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EnviadorEmail enviadorEmail;
    @Mock private MontadorEmail montadorEmail;
    @Mock private BloqueioLoginService bloqueioLoginService;

    @InjectMocks
    private RecuperacaoSenhaServiceImpl servico;

    private TokenRecuperacao token(Discente d, Usuario u, LocalDateTime expira) {
        return TokenRecuperacao.builder().tokenHash("resumo").discente(d).usuario(u).expiraEm(expira).build();
    }

    @Test
    @DisplayName("senha curta e confirmação diferente são recusadas antes de consultar o link")
    void validacoesDaSenha() {
        var curta = assertThrows(NegocioException.class, () -> servico.redefinir("abc", "curta", "curta"));
        assertTrue(curta.getMessage().contains("no mínimo 8"));

        var diferente = assertThrows(NegocioException.class, () -> servico.redefinir("abc", SENHA, "Outra#2026"));
        assertEquals("As senhas não conferem.", diferente.getMessage());
        verify(tokenRepository, never()).buscarPorHash(anyString());
    }

    @Test
    @DisplayName("link inexistente, usado ou expirado não redefine a senha")
    void linkInvalido() {
        Discente d = discente(barema(200, 3));
        when(tokenRepository.buscarPorHash(anyString())).thenReturn(Optional.empty());
        assertTrue(assertThrows(NegocioException.class, () -> servico.redefinir("x", SENHA, SENHA))
                .getMessage().startsWith("Link inválido"));

        TokenRecuperacao usado = token(d, null, LocalDateTime.now().plusMinutes(10));
        usado.marcarUsado();
        when(tokenRepository.buscarPorHash(anyString())).thenReturn(Optional.of(usado));
        assertTrue(assertThrows(NegocioException.class, () -> servico.redefinir("x", SENHA, SENHA))
                .getMessage().contains("já foi utilizado"));

        when(tokenRepository.buscarPorHash(anyString()))
                .thenReturn(Optional.of(token(d, null, LocalDateTime.now().minusMinutes(1))));
        assertTrue(assertThrows(NegocioException.class, () -> servico.redefinir("x", SENHA, SENHA))
                .getMessage().contains("expirou"));

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    @DisplayName("redefinir a senha do discente consome o link e libera um bloqueio por tentativas (RF03)")
    void redefineDoDiscente() {
        Discente d = discente(barema(200, 3));
        TokenRecuperacao t = token(d, null, LocalDateTime.now().plusMinutes(10));
        when(tokenRepository.buscarPorHash(anyString())).thenReturn(Optional.of(t));
        when(passwordEncoder.encode(SENHA)).thenReturn("novo-resumo");

        servico.redefinir("token-do-link", SENHA, SENHA);

        assertEquals("novo-resumo", d.getSenhaHash());
        assertNotNull(t.getUsadoEm());
        verify(bloqueioLoginService).liberar(TipoConta.DISCENTE, d.getEmail());
        verify(tokenRepository).save(t);
    }

    @Test
    @DisplayName("o mesmo vale para usuário institucional")
    void usuarioInstitucional() {
        Usuario u = usuario("Maria Avaliadora", PerfilUsuario.AVALIADOR);
        when(tokenRepository.buscarPorHash(anyString()))
                .thenReturn(Optional.of(token(null, u, LocalDateTime.now().plusMinutes(10))));
        when(passwordEncoder.encode(SENHA)).thenReturn("novo-resumo");

        servico.redefinir("token-do-link", SENHA, SENHA);

        assertEquals("novo-resumo", u.getSenhaHash());
        verify(bloqueioLoginService).liberar(TipoConta.USUARIO, u.getEmail());
    }
}
