package br.edu.ifba.atividades_complementares.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;

/**
 * Descreve, em frases curtas, o que mudou entre duas versões de um barema.
 * É o que aparece no histórico de versões (RF12). Não acessa o banco.
 */
public final class ComparadorVersoesBarema {

    private ComparadorVersoesBarema() {
    }

    public static List<String> diferencas(BaremaSnapshot anterior, BaremaSnapshot atual) {
        List<String> mudancas = new ArrayList<>();
        if (anterior == null || atual == null) {
            return mudancas;
        }

        // ── Dados gerais ─────────────────────────────────────────────────
        if (!Objects.equals(anterior.nome(), atual.nome())) {
            mudancas.add("Nome: " + aspas(anterior.nome()) + " → " + aspas(atual.nome()));
        }
        if (!Objects.equals(anterior.anoPpc(), atual.anoPpc())) {
            mudancas.add("Ano do PPC: " + texto(anterior.anoPpc()) + " → " + texto(atual.anoPpc()));
        }
        if (!Objects.equals(anterior.horasTotaisExigidas(), atual.horasTotaisExigidas())) {
            mudancas.add("Horas exigidas: " + horas(anterior.horasTotaisExigidas())
                    + " → " + horas(atual.horasTotaisExigidas()));
        }
        if (!Objects.equals(anterior.minimoCategorias(), atual.minimoCategorias())) {
            mudancas.add("Mínimo de categorias pontuadas: " + texto(anterior.minimoCategorias())
                    + " → " + texto(atual.minimoCategorias()));
        }
        if (!Objects.equals(anterior.codImportacao(), atual.codImportacao())) {
            mudancas.add("Código de importação: " + codigo(anterior.codImportacao())
                    + " → " + codigo(atual.codImportacao()));
        }

        // ── Categorias ───────────────────────────────────────────────────
        Map<UUID, BaremaSnapshot.Categoria> catsAntes = categoriasPorId(anterior);
        Map<UUID, BaremaSnapshot.Categoria> catsDepois = categoriasPorId(atual);

        for (BaremaSnapshot.Categoria c : catsDepois.values()) {
            BaremaSnapshot.Categoria antes = catsAntes.get(c.id());
            if (antes == null) {
                mudancas.add("Categoria incluída: " + c.nome() + " (teto de " + horas(c.horasMaximas()) + ")");
            } else if (!Objects.equals(antes.horasMaximas(), c.horasMaximas())) {
                mudancas.add("Teto da categoria " + c.nome() + ": " + horas(antes.horasMaximas())
                        + " → " + horas(c.horasMaximas()));
            }
        }
        for (BaremaSnapshot.Categoria c : catsAntes.values()) {
            if (!catsDepois.containsKey(c.id())) {
                mudancas.add("Categoria removida: " + c.nome());
            }
        }
        if (!ordemComum(new ArrayList<>(catsAntes.keySet()), new ArrayList<>(catsDepois.keySet()))) {
            mudancas.add("Ordem de exibição das categorias alterada");
        }

        // ── Tipos de atividade ───────────────────────────────────────────
        Map<UUID, LocalTipo> tiposAntes = tiposPorId(anterior);
        Map<UUID, LocalTipo> tiposDepois = tiposPorId(atual);

        for (LocalTipo t : tiposDepois.values()) {
            LocalTipo antes = tiposAntes.get(t.tipo().id());
            if (antes == null) {
                mudancas.add("Tipo incluído em " + t.categoria() + ": " + t.tipo().descricao()
                        + " (" + horas(t.tipo().valorPorRegistro()) + " por registro, até "
                        + texto(t.tipo().maxUtilizacoes()) + " utilização(ões))");
                continue;
            }
            List<String> campos = new ArrayList<>();
            if (!Objects.equals(antes.tipo().valorPorRegistro(), t.tipo().valorPorRegistro())) {
                campos.add("valor por registro " + horas(antes.tipo().valorPorRegistro())
                        + " → " + horas(t.tipo().valorPorRegistro()));
            }
            if (!Objects.equals(antes.tipo().maxUtilizacoes(), t.tipo().maxUtilizacoes())) {
                campos.add("máximo de utilizações " + texto(antes.tipo().maxUtilizacoes())
                        + " → " + texto(t.tipo().maxUtilizacoes()));
            }
            if (!Objects.equals(antes.tipo().unidadeId(), t.tipo().unidadeId())) {
                campos.add("unidade " + texto(antes.tipo().unidade()) + " → " + texto(t.tipo().unidade()));
            }
            if (!campos.isEmpty()) {
                mudancas.add(t.tipo().descricao() + " (" + t.categoria() + "): " + String.join("; ", campos));
            }
        }
        for (LocalTipo t : tiposAntes.values()) {
            if (!tiposDepois.containsKey(t.tipo().id())) {
                mudancas.add("Tipo removido de " + t.categoria() + ": " + t.tipo().descricao());
            }
        }
        for (BaremaSnapshot.Categoria c : catsDepois.values()) {
            BaremaSnapshot.Categoria antes = catsAntes.get(c.id());
            if (antes == null) continue;
            List<UUID> idsAntes = antes.tipos().stream().map(BaremaSnapshot.Tipo::id).toList();
            List<UUID> idsDepois = c.tipos().stream().map(BaremaSnapshot.Tipo::id).toList();
            if (!ordemComum(idsAntes, idsDepois)) {
                mudancas.add("Ordem dos tipos de atividade alterada em " + c.nome());
            }
        }

        return mudancas;
    }

    /** Tipo com o nome da categoria em que aparece, para as mensagens. */
    private record LocalTipo(String categoria, BaremaSnapshot.Tipo tipo) {}

    private static Map<UUID, BaremaSnapshot.Categoria> categoriasPorId(BaremaSnapshot s) {
        Map<UUID, BaremaSnapshot.Categoria> mapa = new LinkedHashMap<>();
        for (BaremaSnapshot.Categoria c : s.categorias()) {
            if (c.id() != null) mapa.put(c.id(), c);
        }
        return mapa;
    }

    private static Map<UUID, LocalTipo> tiposPorId(BaremaSnapshot s) {
        Map<UUID, LocalTipo> mapa = new LinkedHashMap<>();
        for (BaremaSnapshot.Categoria c : s.categorias()) {
            for (BaremaSnapshot.Tipo t : c.tipos()) {
                mapa.put(t.id(), new LocalTipo(c.nome(), t));
            }
        }
        return mapa;
    }

    /**
     * Verdadeiro se os itens presentes nas duas listas aparecem na mesma
     * ordem. Inclusões e remoções são relatadas à parte; aqui só interessa
     * se algum item trocou de posição em relação aos demais.
     */
    private static boolean ordemComum(List<UUID> antes, List<UUID> depois) {
        List<UUID> a = antes.stream().filter(depois::contains).toList();
        List<UUID> b = depois.stream().filter(antes::contains).toList();
        return a.equals(b);
    }

    private static String horas(Integer valor) {
        return valor == null ? "—" : valor + "h";
    }

    private static String texto(Object valor) {
        return valor == null ? "—" : valor.toString();
    }

    private static String aspas(String valor) {
        return valor == null ? "—" : "“" + valor + "”";
    }

    private static String codigo(String valor) {
        return valor == null ? "sem código" : "“" + valor + "”";
    }
}
