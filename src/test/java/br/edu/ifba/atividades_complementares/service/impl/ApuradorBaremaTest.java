package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static br.edu.ifba.atividades_complementares.Fabrica.registro;
import static br.edu.ifba.atividades_complementares.Fabrica.subcategoria;
import static br.edu.ifba.atividades_complementares.Fabrica.tipo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;

/**
 * A conferência contra o barema: o que vale para o parecer, a análise e os
 * relatórios. Barema de referência: 200h exigidas, mínimo de 3 categorias.
 */
@DisplayName("ApuradorBarema — apuração das horas contra o barema")
class ApuradorBaremaTest {

    private static final Predicate<RegistroAtividade> APROVADAS = r -> r.getStatus() == StatusRegistro.APROVADA;

    private final BaremaCategoriaRepository repositorio = mock(BaremaCategoriaRepository.class);
    private final ApuradorBarema apurador = new ApuradorBarema(repositorio);

    private Barema barema;
    private Discente discente;
    private Categoria ensino, pesquisa, extensao;
    private List<BaremaCategoria> categorias;
    private TipoAtividade monitoria, iniciacao, curso;

    @BeforeEach
    void preparar() {
        barema = barema(200, 3);
        discente = discente(barema);
        ensino = categoria("Ensino");
        pesquisa = categoria("Pesquisa");
        extensao = categoria("Extensão");
        // Ordem de exibição propositalmente diferente da ordem da lista
        categorias = List.of(
                categoriaNoBarema(barema, pesquisa, 80, 2),
                categoriaNoBarema(barema, ensino, 60, 1),
                categoriaNoBarema(barema, extensao, 80, 3));
        monitoria = tipo("Monitoria", ensino);
        iniciacao = tipo("Iniciação científica", subcategoria("Projetos", pesquisa));
        curso = tipo("Curso de extensão", extensao);
    }

    private ApuradorBarema.Resultado apurar(List<RegistroAtividade> registros) {
        return apurador.apurar(barema, categorias, registros, APROVADAS, "Nenhuma atividade foi aprovada.");
    }

    @Test
    @DisplayName("as horas de cada categoria ficam limitadas ao teto (h = min(T, Σ))")
    void tetoPorCategoria() {
        var r = apurar(List.of(
                registro(discente, monitoria, 40, StatusRegistro.APROVADA),
                registro(discente, monitoria, 40, StatusRegistro.APROVADA)));

        assertEquals(60, r.horas());
        assertEquals(80, r.detalhe().get(0).horasComputadas());
        assertEquals(60, r.detalhe().get(0).horasAproveitadas());
    }

    @Test
    @DisplayName("barema cumprido: horas e mínimo de categorias atingidos, sem pendências")
    void requisitosAtendidos() {
        var r = apurar(List.of(
                registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                registro(discente, iniciacao, 80, StatusRegistro.APROVADA),
                registro(discente, curso, 60, StatusRegistro.APROVADA)));

        assertEquals(200, r.horas());
        assertEquals(3, r.categorias());
        assertTrue(r.requisitosAtendidos());
        assertEquals(List.of(), r.pendencias());
    }

    @Test
    @DisplayName("horas suficientes em poucas categorias não cumprem o mínimo de categorias")
    void minimoDeCategorias() {
        Barema b = barema(100, 3);
        List<BaremaCategoria> cats = List.of(categoriaNoBarema(b, ensino, 60, 1), categoriaNoBarema(b, pesquisa, 80, 2));
        var r = apurador.apurar(b, cats, List.of(
                registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                registro(discente, iniciacao, 80, StatusRegistro.APROVADA)), APROVADAS, "vazio");

        assertEquals(140, r.horas());
        assertFalse(r.requisitosAtendidos());
        assertEquals(List.of("Faltam 1 categoria(s) pontuada(s) para atingir o mínimo de 3."), r.pendencias());
    }

    @Test
    @DisplayName("informa quantas horas faltam")
    void horasFaltantes() {
        var r = apurar(List.of(
                registro(discente, monitoria, 30, StatusRegistro.APROVADA),
                registro(discente, iniciacao, 30, StatusRegistro.APROVADA),
                registro(discente, curso, 30, StatusRegistro.APROVADA)));

        assertEquals(List.of("Faltam 110h para completar as 200h exigidas."), r.pendencias());
    }

    @Test
    @DisplayName("só contam as atividades aceitas pelo filtro (aqui, as aprovadas)")
    void filtro() {
        var r = apurar(List.of(
                registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                registro(discente, iniciacao, 80, StatusRegistro.REJEITADA),
                registro(discente, curso, 80, StatusRegistro.PENDENTE)));

        assertEquals(60, r.horas());
        assertEquals(1, r.categorias());
        assertEquals(1, r.totalAtividades());
    }

    @Test
    @DisplayName("sem atividade aceita, a pendência traz o rótulo informado")
    void nenhumaAtividade() {
        var r = apurar(List.of(registro(discente, monitoria, 60, StatusRegistro.REJEITADA)));

        assertEquals(0, r.totalAtividades());
        assertEquals("Nenhuma atividade foi aprovada.", r.pendencias().get(0));
    }

    @Test
    @DisplayName("tipo ligado a subcategoria conta na categoria-mãe")
    void subcategoriaHerdaCategoria() {
        var r = apurar(List.of(registro(discente, iniciacao, 50, StatusRegistro.APROVADA)));

        assertEquals("Pesquisa", r.detalhe().get(0).nome());
        assertEquals(50, r.horas());
    }

    @Test
    @DisplayName("atividade de categoria fora do barema não entra na conta")
    void categoriaForaDoBarema() {
        TipoAtividade estranho = tipo("Outro", categoria("Gestão"));
        var r = apurar(List.of(registro(discente, estranho, 50, StatusRegistro.APROVADA)));

        assertEquals(0, r.horas());
        assertEquals(1, r.totalAtividades());
    }

    @Test
    @DisplayName("o detalhe segue a ordem de exibição das categorias no barema")
    void ordemDeExibicao() {
        var r = apurar(List.of(
                registro(discente, curso, 10, StatusRegistro.APROVADA),
                registro(discente, iniciacao, 10, StatusRegistro.APROVADA),
                registro(discente, monitoria, 10, StatusRegistro.APROVADA)));

        assertEquals(List.of("Ensino", "Pesquisa", "Extensão"),
                r.detalhe().stream().map(c -> c.nome()).toList());
    }

    @Test
    @DisplayName("discente sem barema recebe a pendência correspondente")
    void semBarema() {
        var r = apurador.apurar(null, List.of(), APROVADAS, "vazio");

        assertFalse(r.requisitosAtendidos());
        assertEquals(List.of("O discente não possui barema vinculado."), r.pendencias());
    }

    @Test
    @DisplayName("a versão que lê as categorias do repositório chega ao mesmo resultado")
    void leituraDoRepositorio() {
        when(repositorio.findByBaremaId(barema.getId())).thenReturn(categorias);
        List<RegistroAtividade> registros = List.of(
                registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                registro(discente, curso, 90, StatusRegistro.APROVADA));

        var direto = apurar(registros);
        var lido = apurador.apurar(barema, registros, APROVADAS, "Nenhuma atividade foi aprovada.");

        assertEquals(direto, lido);
        assertEquals(140, lido.horas());
    }
}
