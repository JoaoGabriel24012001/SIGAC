package br.edu.ifba.atividades_complementares.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifba.atividades_complementares.model.TentativaLogin;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.repository.TentativaLoginRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("BloqueioLoginService — regras do bloqueio por tentativas (RF03)")
class BloqueioLoginServiceImplTest {

    private static final ZoneId FUSO = ZoneId.of("America/Bahia");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 16, 10, 0);
    private static final String EMAIL = "ana@teste.invalid";

    @Mock
    private TentativaLoginRepository repository;

    private BloqueioLoginServiceImpl servico;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO);
        servico = new BloqueioLoginServiceImpl(repository, relogio, 5, 15, 15);
    }

    private TentativaLogin comFalhas(int falhas) {
        return TentativaLogin.builder()
                .tipoConta(TipoConta.USUARIO)
                .identificador(EMAIL)
                .falhas(falhas)
                .primeiraFalhaEm(AGORA.minusMinutes(2))
                .build();
    }

    @Test
    @DisplayName("conta a falha travando o registro e bloqueia ao atingir o limite")
    void registraFalhaEBloqueia() {
        TentativaLogin existente = comFalhas(4);
        when(repository.buscarParaAtualizar(TipoConta.USUARIO, EMAIL)).thenReturn(Optional.of(existente));

        assertTrue(servico.registrarFalha(TipoConta.USUARIO, EMAIL));

        verify(repository).garantirRegistro(any(), eq("USUARIO"), eq(EMAIL), eq(AGORA));
        verify(repository).save(existente);
        assertEquals(AGORA.plusMinutes(15), existente.getBloqueadoAte());
    }

    @Test
    @DisplayName("falha abaixo do limite não bloqueia")
    void falhaSemBloqueio() {
        when(repository.buscarParaAtualizar(TipoConta.USUARIO, EMAIL)).thenReturn(Optional.of(comFalhas(1)));

        assertFalse(servico.registrarFalha(TipoConta.USUARIO, EMAIL));
    }

    @Test
    @DisplayName("o e-mail é contado sem espaços e em minúsculas")
    void normalizaOIdentificador() {
        when(repository.buscarParaAtualizar(TipoConta.DISCENTE, EMAIL)).thenReturn(Optional.of(comFalhas(0)));

        servico.registrarFalha(TipoConta.DISCENTE, "  Ana@Teste.INVALID ");

        verify(repository).garantirRegistro(any(), eq("DISCENTE"), eq(EMAIL), any());
    }

    @Test
    @DisplayName("e-mail vazio não é contado")
    void identificadorVazio() {
        assertFalse(servico.registrarFalha(TipoConta.USUARIO, "   "));
        assertFalse(servico.registrarFalha(TipoConta.USUARIO, null));
        assertEquals(0, servico.minutosRestantes(TipoConta.USUARIO, null));
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("máximo de tentativas igual a zero desliga o bloqueio")
    void bloqueioDesligado() {
        Clock relogio = Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO);
        BloqueioLoginServiceImpl desligado = new BloqueioLoginServiceImpl(repository, relogio, 0, 15, 15);

        assertFalse(desligado.registrarFalha(TipoConta.USUARIO, EMAIL));
        assertEquals(0, desligado.minutosRestantes(TipoConta.USUARIO, EMAIL));
        assertEquals(Set.of(), desligado.identificadoresBloqueados(TipoConta.USUARIO));
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("informa os minutos restantes de um bloqueio em vigor")
    void minutosRestantes() {
        TentativaLogin bloqueada = comFalhas(5);
        bloqueada.setBloqueadoAte(AGORA.plusMinutes(10));
        when(repository.findByTipoContaAndIdentificador(TipoConta.USUARIO, EMAIL)).thenReturn(Optional.of(bloqueada));

        assertEquals(10, servico.minutosRestantes(TipoConta.USUARIO, EMAIL));
    }

    @Test
    @DisplayName("sem registro, não há bloqueio")
    void semRegistro() {
        when(repository.findByTipoContaAndIdentificador(TipoConta.USUARIO, EMAIL)).thenReturn(Optional.empty());

        assertEquals(0, servico.minutosRestantes(TipoConta.USUARIO, EMAIL));
    }

    @Test
    @DisplayName("login bem-sucedido e liberação removem a contagem")
    void sucessoELiberacao() {
        when(repository.remover(TipoConta.USUARIO, EMAIL)).thenReturn(1, 0);

        servico.registrarSucesso(TipoConta.USUARIO, EMAIL);
        assertFalse(servico.liberar(TipoConta.USUARIO, EMAIL.toUpperCase()));
        verify(repository, org.mockito.Mockito.times(2)).remover(TipoConta.USUARIO, EMAIL);
    }

    @Test
    @DisplayName("lista os e-mails com bloqueio em vigor")
    void bloqueados() {
        TentativaLogin a = comFalhas(5);
        when(repository.buscarBloqueadas(TipoConta.DISCENTE, AGORA)).thenReturn(List.of(a));

        assertEquals(Set.of(EMAIL), servico.identificadoresBloqueados(TipoConta.DISCENTE));
    }

    @Test
    @DisplayName("a limpeza só apaga o que já está fora da janela, com um dia de folga")
    void limpeza() {
        when(repository.removerAntigos(AGORA, AGORA.minusMinutes(15).minusDays(1))).thenReturn(3);

        assertEquals(3, servico.removerAntigos());
        verify(repository, never()).remover(any(), anyString());
    }
}
