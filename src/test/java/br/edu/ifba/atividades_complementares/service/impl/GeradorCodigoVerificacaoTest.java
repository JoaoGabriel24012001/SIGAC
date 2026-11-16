package br.edu.ifba.atividades_complementares.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("GeradorCodigoVerificacao — código impresso no parecer")
class GeradorCodigoVerificacaoTest {

    private final GeradorCodigoVerificacao gerador = new GeradorCodigoVerificacao();

    @Test
    @DisplayName("gera 12 caracteres do alfabeto sem ambiguidade (sem I, L, O e U)")
    void formato() {
        for (int i = 0; i < 200; i++) {
            String codigo = gerador.gerar();
            assertEquals(12, codigo.length());
            assertTrue(codigo.matches("[0-9A-HJKMNP-TV-Z]{12}"), codigo);
        }
    }

    @Test
    @DisplayName("códigos gerados em sequência não se repetem")
    void unicidade() {
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codigos.add(gerador.gerar());
        }
        assertEquals(1000, codigos.size());
    }

    @Test
    @DisplayName("a normalização aceita hífens, minúsculas e letras confundíveis")
    void normalizacao() {
        assertEquals("1A2B3C4D5E6F", gerador.normalizar("1a2b-3c4d-5e6f"));
        assertEquals("1100V0", gerador.normalizar(" iL oo-u O "));
        assertEquals("", gerador.normalizar(null));
    }

    @Test
    @DisplayName("formata em blocos de quatro para leitura no papel")
    void formatacao() {
        assertEquals("ABCD-EFGH-JKMN", gerador.formatar("ABCDEFGHJKMN"));
        assertEquals("", gerador.formatar(null));
    }
}
