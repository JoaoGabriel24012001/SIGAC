package br.edu.ifba.atividades_complementares.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot.Categoria;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot.Tipo;

@DisplayName("ComparadorVersoesBarema — o que mudou entre duas versões (RF12)")
class ComparadorVersoesBaremaTest {

    private static final UUID ENSINO = UUID.randomUUID(), PESQUISA = UUID.randomUUID();
    private static final UUID MONITORIA = UUID.randomUUID(), TUTORIA = UUID.randomUUID(), IC = UUID.randomUUID();
    private static final UUID SEMESTRE = UUID.randomUUID(), HORA = UUID.randomUUID();

    private static Tipo tipo(UUID id, String nome, UUID unidade, String nomeUnidade, int valor, int usos) {
        return new Tipo(id, nome, null, unidade, nomeUnidade, valor, usos, valor * usos);
    }

    private static BaremaSnapshot base() {
        return new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, null, List.of(
                new Categoria(ENSINO, "Ensino", 60, List.of(
                        tipo(MONITORIA, "Monitoria", SEMESTRE, "Semestre", 30, 2),
                        tipo(TUTORIA, "Tutoria", SEMESTRE, "Semestre", 20, 2))),
                new Categoria(PESQUISA, "Pesquisa", 80, List.of(
                        tipo(IC, "Iniciação científica", SEMESTRE, "Semestre", 40, 2)))));
    }

    @Test
    @DisplayName("versões iguais não têm diferenças; sem versão anterior também não")
    void semDiferencas() {
        assertEquals(List.of(), ComparadorVersoesBarema.diferencas(base(), base()));
        assertEquals(List.of(), ComparadorVersoesBarema.diferencas(null, base()));
    }

    @Test
    @DisplayName("descreve mudanças nos dados gerais")
    void dadosGerais() {
        BaremaSnapshot depois = new BaremaSnapshot("PPC 2024 (revisado)", (short) 2025, 220, 4, "1288",
                base().categorias());

        assertEquals(List.of(
                "Nome: “PPC 2024” → “PPC 2024 (revisado)”",
                "Ano do PPC: 2024 → 2025",
                "Horas exigidas: 200h → 220h",
                "Mínimo de categorias pontuadas: 3 → 4",
                "Código de importação: sem código → “1288”"),
                ComparadorVersoesBarema.diferencas(base(), depois));
    }

    @Test
    @DisplayName("descreve categoria incluída, removida e teto alterado")
    void categorias() {
        UUID extensao = UUID.randomUUID();
        BaremaSnapshot depois = new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, null, List.of(
                new Categoria(ENSINO, "Ensino", 80, base().categorias().get(0).tipos()),
                new Categoria(extensao, "Extensão", 60, List.of())));

        List<String> d = ComparadorVersoesBarema.diferencas(base(), depois);

        assertTrue(d.contains("Teto da categoria Ensino: 60h → 80h"), d.toString());
        assertTrue(d.contains("Categoria incluída: Extensão (teto de 60h)"), d.toString());
        assertTrue(d.contains("Categoria removida: Pesquisa"), d.toString());
        assertTrue(d.contains("Tipo removido de Pesquisa: Iniciação científica"), d.toString());
    }

    @Test
    @DisplayName("descreve tipo incluído e valores alterados de um tipo")
    void tipos() {
        UUID estagio = UUID.randomUUID();
        BaremaSnapshot depois = new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, null, List.of(
                new Categoria(ENSINO, "Ensino", 60, List.of(
                        tipo(MONITORIA, "Monitoria", HORA, "Hora", 20, 3),
                        tipo(TUTORIA, "Tutoria", SEMESTRE, "Semestre", 20, 2),
                        tipo(estagio, "Estágio docente", SEMESTRE, "Semestre", 30, 1))),
                base().categorias().get(1)));

        assertEquals(List.of(
                "Monitoria (Ensino): valor por registro 30h → 20h; máximo de utilizações 2 → 3; unidade Semestre → Hora",
                "Tipo incluído em Ensino: Estágio docente (30h por registro, até 1 utilização(ões))"),
                ComparadorVersoesBarema.diferencas(base(), depois));
    }

    @Test
    @DisplayName("aponta mudança de ordem de categorias e de tipos")
    void ordem() {
        List<Categoria> invertidas = new ArrayList<>(base().categorias());
        java.util.Collections.reverse(invertidas);
        Categoria ensino = invertidas.get(1);
        invertidas.set(1, new Categoria(ensino.id(), ensino.nome(), ensino.horasMaximas(),
                List.of(ensino.tipos().get(1), ensino.tipos().get(0))));
        BaremaSnapshot depois = new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, null, invertidas);

        assertEquals(List.of("Ordem de exibição das categorias alterada", "Ordem dos tipos de atividade alterada em Ensino"),
                ComparadorVersoesBarema.diferencas(base(), depois));
    }
}
