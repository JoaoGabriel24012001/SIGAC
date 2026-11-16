package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.subcategoria;
import static br.edu.ifba.atividades_complementares.Fabrica.tipo;
import static br.edu.ifba.atividades_complementares.Fabrica.tipoNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.unidade;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.UnidadeTipoAtividade;

@DisplayName("MontadorRegrasBarema — cópia das regras para o histórico (RF12)")
class MontadorRegrasBaremaTest {

    @Test
    @DisplayName("agrupa os tipos sob as categorias, na ordem de exibição do barema")
    void agrupaEOrdena() {
        Barema b = barema(200, 3);
        Categoria ensino = categoria("Ensino"), pesquisa = categoria("Pesquisa");
        UnidadeTipoAtividade semestre = unidade("Semestre");
        TipoAtividade monitoria = tipo("Monitoria", ensino);
        TipoAtividade tutoria = tipo("Tutoria", ensino);
        TipoAtividade ic = tipo("Iniciação científica", subcategoria("Projetos", pesquisa));

        BaremaSnapshot s = MontadorRegrasBarema.montar(b,
                List.of(categoriaNoBarema(b, pesquisa, 80, 2), categoriaNoBarema(b, ensino, 60, 1)),
                List.of(tipoNoBarema(b, tutoria, semestre, 20, 2, 2),
                        tipoNoBarema(b, ic, semestre, 40, 2, 1),
                        tipoNoBarema(b, monitoria, semestre, 30, 2, 1)));

        assertEquals(200, s.horasTotaisExigidas());
        assertEquals(List.of("Ensino", "Pesquisa"), s.categorias().stream().map(BaremaSnapshot.Categoria::nome).toList());
        assertEquals(List.of("Monitoria", "Tutoria"),
                s.categorias().get(0).tipos().stream().map(BaremaSnapshot.Tipo::descricao).toList());
        BaremaSnapshot.Tipo t = s.categorias().get(1).tipos().get(0);
        assertEquals("Projetos", t.subcategoria());
        assertEquals("Semestre", t.unidade());
        assertEquals(80, t.maximoTotal());
    }

    @Test
    @DisplayName("tipo cuja categoria não está no barema fica em grupo separado, sem se perder")
    void tipoSemCategoria() {
        Barema b = barema(200, 3);
        TipoAtividade avulso = tipo("Avulso", categoria("Gestão"));

        BaremaSnapshot s = MontadorRegrasBarema.montar(b, List.of(),
                List.of(tipoNoBarema(b, avulso, unidade("Evento"), 10, 1, 1)));

        assertEquals(1, s.categorias().size());
        assertNull(s.categorias().get(0).id());
        assertEquals(MontadorRegrasBarema.GRUPO_SEM_CATEGORIA, s.categorias().get(0).nome());
        assertEquals(1, s.totalTipos());
    }
}
