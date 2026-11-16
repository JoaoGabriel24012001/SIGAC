package br.edu.ifba.atividades_complementares.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;

/**
 * Monta a cópia das regras de um barema ({@link BaremaSnapshot}) a partir
 * das entidades já carregadas. Não acessa o banco.
 */
public final class MontadorRegrasBarema {

    /** Grupo dos tipos cuja categoria não está no barema (dados inconsistentes). */
    static final String GRUPO_SEM_CATEGORIA = "Tipos sem categoria no barema";

    private static final Comparator<BaremaCategoria> ORDEM_CATEGORIA =
            Comparator.comparingInt(bc -> bc.getOrdemExibicao() == null
                    ? Integer.MAX_VALUE : bc.getOrdemExibicao());

    private static final Comparator<BaremaTipoAtividade> ORDEM_TIPO =
            Comparator.comparingInt(bt -> bt.getOrdemExibicao() == null
                    ? Integer.MAX_VALUE : bt.getOrdemExibicao());

    private MontadorRegrasBarema() {
    }

    public static BaremaSnapshot montar(Barema barema,
                                        List<BaremaCategoria> categorias,
                                        List<BaremaTipoAtividade> tipos) {
        List<BaremaCategoria> cats = new ArrayList<>(categorias);
        cats.sort(ORDEM_CATEGORIA);

        Set<UUID> idsCategorias = new HashSet<>();
        for (BaremaCategoria bc : cats) {
            idsCategorias.add(bc.getCategoria().getId());
        }

        List<BaremaTipoAtividade> tiposOrdenados = new ArrayList<>(tipos);
        tiposOrdenados.sort(ORDEM_TIPO);

        Map<UUID, List<BaremaSnapshot.Tipo>> porCategoria = new LinkedHashMap<>();
        List<BaremaSnapshot.Tipo> semCategoria = new ArrayList<>();
        for (BaremaTipoAtividade bt : tiposOrdenados) {
            UUID categoria = ApuradorBarema.categoriaDe(bt.getTipoAtividade());
            BaremaSnapshot.Tipo tipo = tipo(bt);
            if (categoria != null && idsCategorias.contains(categoria)) {
                porCategoria.computeIfAbsent(categoria, k -> new ArrayList<>()).add(tipo);
            } else {
                semCategoria.add(tipo);
            }
        }

        List<BaremaSnapshot.Categoria> resultado = new ArrayList<>();
        for (BaremaCategoria bc : cats) {
            UUID id = bc.getCategoria().getId();
            resultado.add(new BaremaSnapshot.Categoria(
                    id, bc.getCategoria().getNome(), bc.getHorasMaximas(),
                    porCategoria.getOrDefault(id, List.of())));
        }
        if (!semCategoria.isEmpty()) {
            resultado.add(new BaremaSnapshot.Categoria(null, GRUPO_SEM_CATEGORIA, null, semCategoria));
        }

        return new BaremaSnapshot(
                barema.getNome(),
                barema.getAnoPpc(),
                barema.getHorasTotaisExigidas(),
                barema.getMinimoCategorias(),
                barema.getCodImportacao(),
                resultado);
    }

    private static BaremaSnapshot.Tipo tipo(BaremaTipoAtividade bt) {
        TipoAtividade t = bt.getTipoAtividade();
        return new BaremaSnapshot.Tipo(
                t.getId(),
                t.getDescricao(),
                t.getSubcategoria() != null ? t.getSubcategoria().getNome() : null,
                bt.getUnidade() != null ? bt.getUnidade().getId() : null,
                bt.getUnidade() != null ? bt.getUnidade().getDescricao() : null,
                bt.getValorPorRegistro(),
                bt.getMaxUtilizacoes(),
                bt.getMaximoTotal());
    }
}
