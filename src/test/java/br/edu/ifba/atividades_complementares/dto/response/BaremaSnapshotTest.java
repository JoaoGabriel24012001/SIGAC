package br.edu.ifba.atividades_complementares.dto.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BaremaSnapshot — quando duas cópias têm as mesmas regras (RF12)")
class BaremaSnapshotTest {

    private static final UUID ENSINO = UUID.randomUUID();
    private static final UUID MONITORIA = UUID.randomUUID();
    private static final UUID SEMESTRE = UUID.randomUUID();

    static BaremaSnapshot regras(String nomeCategoria, String nomeTipo, UUID unidade, int teto, int valor) {
        return new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, "1288",
                List.of(new BaremaSnapshot.Categoria(ENSINO, nomeCategoria, teto, List.of(
                        new BaremaSnapshot.Tipo(MONITORIA, nomeTipo, null, unidade, "Semestre", valor, 2, valor * 2)))));
    }

    @Test
    @DisplayName("renomear categoria ou tipo no catálogo não muda as regras")
    void rotulosNaoContam() {
        BaremaSnapshot antes = regras("Ensino", "Monitoria", SEMESTRE, 60, 30);
        BaremaSnapshot depois = regras("Atividades de ensino", "Monitoria acadêmica", SEMESTRE, 60, 30);

        assertTrue(antes.mesmasRegras(depois));
        assertFalse(antes.equals(depois));
    }

    @Test
    @DisplayName("teto, valor e unidade fazem parte das regras")
    void valoresContam() {
        BaremaSnapshot base = regras("Ensino", "Monitoria", SEMESTRE, 60, 30);

        assertFalse(base.mesmasRegras(regras("Ensino", "Monitoria", SEMESTRE, 80, 30)));
        assertFalse(base.mesmasRegras(regras("Ensino", "Monitoria", SEMESTRE, 60, 20)));
        assertFalse(base.mesmasRegras(regras("Ensino", "Monitoria", UUID.randomUUID(), 60, 30)));
        assertFalse(base.mesmasRegras(null));
    }

    @Test
    @DisplayName("conta os tipos de todas as categorias e tolera listas nulas")
    void totalDeTipos() {
        assertEquals(1, regras("Ensino", "Monitoria", SEMESTRE, 60, 30).totalTipos());
        BaremaSnapshot vazio = new BaremaSnapshot("X", (short) 2024, 100, 0, null, null);
        assertEquals(0, vazio.totalTipos());
        assertEquals(List.of(), vazio.categorias());
    }
}
