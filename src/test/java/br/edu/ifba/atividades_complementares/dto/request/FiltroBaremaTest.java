package br.edu.ifba.atividades_complementares.dto.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.edu.ifba.atividades_complementares.Fabrica;
import br.edu.ifba.atividades_complementares.model.Barema;

@DisplayName("FiltroBarema — consulta de baremas por PPC, situação e identificação (RF14)")
class FiltroBaremaTest {

    private Barema barema(short ano, boolean ativo, String nome, String codigo) {
        Barema b = Fabrica.barema(200, 3);
        b.setAnoPpc(ano);
        b.setNome(nome);
        b.setCodImportacao(codigo);
        if (!ativo) b.inativar(java.time.LocalDateTime.now());
        return b;
    }

    @Test
    @DisplayName("parâmetros da tela são lidos sem erro, inclusive os inválidos")
    void leitura() {
        FiltroBarema f = FiltroBarema.de("2024", "inativo", "  Sistemas ");
        assertEquals((short) 2024, f.anoPpc());
        assertEquals(Boolean.FALSE, f.ativo());
        assertEquals("Sistemas", f.termo());
        assertEquals("INATIVO", f.status());

        FiltroBarema invalido = FiltroBarema.de("vinte", "talvez", "  ");
        assertTrue(invalido.isVazio());
        assertNull(invalido.anoPpc());
        assertEquals("", invalido.status());
    }

    @Test
    @DisplayName("filtra pela versão do PPC")
    void porAno() {
        FiltroBarema f = FiltroBarema.de("2024", null, null);
        assertTrue(f.aceita(barema((short) 2024, true, "PPC 2024", null)));
        assertFalse(f.aceita(barema((short) 2017, true, "PPC 2017", null)));
    }

    @Test
    @DisplayName("filtra pela situação")
    void porSituacao() {
        Barema ativo = barema((short) 2024, true, "PPC 2024", null);
        Barema inativo = barema((short) 2017, false, "PPC 2017", null);

        assertTrue(FiltroBarema.de(null, "ATIVO", null).aceita(ativo));
        assertFalse(FiltroBarema.de(null, "ATIVO", null).aceita(inativo));
        assertTrue(FiltroBarema.de(null, "INATIVO", null).aceita(inativo));
        assertTrue(FiltroBarema.vazio().aceita(inativo));
    }

    @Test
    @DisplayName("identificação procura no nome e no código, sem diferenciar acentos e maiúsculas")
    void porIdentificacao() {
        Barema b = barema((short) 2024, true, "Bacharelado em Sistemas de Informação", "1288 - BSI - 2024.1");

        assertTrue(FiltroBarema.de(null, null, "informacao").aceita(b));
        assertTrue(FiltroBarema.de(null, null, "SISTEMAS").aceita(b));
        assertTrue(FiltroBarema.de(null, null, "1288").aceita(b));
        assertFalse(FiltroBarema.de(null, null, "Licenciatura").aceita(b));
    }

    @Test
    @DisplayName("os filtros se combinam")
    void combinados() {
        Barema b = barema((short) 2024, false, "PPC 2024", null);
        assertFalse(FiltroBarema.de("2024", "ATIVO", "PPC").aceita(b));
        assertTrue(FiltroBarema.de("2024", "INATIVO", "ppc").aceita(b));
    }
}
