package br.edu.ifba.atividades_complementares.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.edu.ifba.atividades_complementares.model.enums.TipoConta;

@DisplayName("TentativaLogin — contagem de falhas e bloqueio temporário (RF03)")
class TentativaLoginTest {

    private static final int MAXIMO = 5;
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final Duration BLOQUEIO = Duration.ofMinutes(15);
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 11, 16, 10, 0);

    private TentativaLogin tentativa;

    @BeforeEach
    void preparar() {
        tentativa = TentativaLogin.builder()
                .tipoConta(TipoConta.DISCENTE)
                .identificador("ana@teste.invalid")
                .build();
    }

    private boolean falhar(LocalDateTime quando) {
        return tentativa.registrarFalha(quando, MAXIMO, JANELA, BLOQUEIO);
    }

    @Test
    @DisplayName("falhas abaixo do limite são contadas sem bloquear")
    void abaixoDoLimite() {
        for (int i = 0; i < MAXIMO - 1; i++) {
            assertFalse(falhar(T0.plusMinutes(i)));
        }
        assertEquals(MAXIMO - 1, tentativa.getFalhas());
        assertNull(tentativa.getBloqueadoAte());
        assertFalse(tentativa.isBloqueada(T0.plusMinutes(5)));
    }

    @Test
    @DisplayName("a falha que atinge o limite bloqueia pelo tempo configurado")
    void atingeOLimite() {
        for (int i = 0; i < MAXIMO - 1; i++) {
            falhar(T0.plusMinutes(i));
        }
        LocalDateTime quinta = T0.plusMinutes(4);
        assertTrue(falhar(quinta));
        assertEquals(quinta.plus(BLOQUEIO), tentativa.getBloqueadoAte());
        assertTrue(tentativa.isBloqueada(quinta.plusMinutes(14)));
        assertFalse(tentativa.isBloqueada(quinta.plus(BLOQUEIO)));
    }

    @Test
    @DisplayName("durante o bloqueio, novas falhas não contam nem prolongam o bloqueio")
    void falhasDuranteOBloqueio() {
        for (int i = 0; i < MAXIMO; i++) {
            falhar(T0);
        }
        LocalDateTime fim = tentativa.getBloqueadoAte();

        assertFalse(falhar(T0.plusMinutes(5)));
        assertEquals(MAXIMO, tentativa.getFalhas());
        assertEquals(fim, tentativa.getBloqueadoAte());
    }

    @Test
    @DisplayName("passada a janela desde a primeira falha, a contagem recomeça")
    void janelaVencida() {
        for (int i = 0; i < MAXIMO - 1; i++) {
            falhar(T0);
        }
        assertFalse(falhar(T0.plus(JANELA).plusSeconds(1)));
        assertEquals(1, tentativa.getFalhas());
    }

    @Test
    @DisplayName("vencido o bloqueio, a contagem recomeça do zero")
    void bloqueioVencido() {
        for (int i = 0; i < MAXIMO; i++) {
            falhar(T0);
        }
        LocalDateTime depois = tentativa.getBloqueadoAte().plusMinutes(1);

        assertFalse(falhar(depois));
        assertEquals(1, tentativa.getFalhas());
        assertNull(tentativa.getBloqueadoAte());
    }

    @Test
    @DisplayName("minutos restantes são arredondados para cima e zerados fora do bloqueio")
    void minutosRestantes() {
        assertEquals(0, tentativa.minutosRestantes(T0));
        for (int i = 0; i < MAXIMO; i++) {
            falhar(T0);
        }
        assertEquals(15, tentativa.minutosRestantes(T0));
        assertEquals(1, tentativa.minutosRestantes(T0.plusMinutes(14).plusSeconds(30)));
        assertEquals(0, tentativa.minutosRestantes(T0.plusMinutes(15)));
    }
}
