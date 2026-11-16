package br.edu.ifba.atividades_complementares.dto.response;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Cópia completa das regras de um barema em um momento (RF12).
 *
 * É o conteúdo de cada versão do histórico, gravado em JSON. Guarda também
 * os nomes do catálogo (categorias, tipos, unidades) como estavam, para que
 * a versão continue legível mesmo que esses nomes mudem depois. A ordem das
 * listas é a ordem de exibição do barema.
 */
public record BaremaSnapshot(
        String nome,
        Short anoPpc,
        Integer horasTotaisExigidas,
        Integer minimoCategorias,
        String codImportacao,
        List<Categoria> categorias
) {

    public BaremaSnapshot {
        categorias = categorias == null ? List.of() : List.copyOf(categorias);
    }

    /**
     * Uma categoria do barema, com o seu teto e os tipos de atividade
     * aceitos nela. O identificador é nulo apenas no grupo dos tipos cuja
     * categoria não faz parte do barema.
     */
    public record Categoria(
            UUID id,
            String nome,
            Integer horasMaximas,
            List<Tipo> tipos
    ) {
        public Categoria {
            tipos = tipos == null ? List.of() : List.copyOf(tipos);
        }
    }

    /** Um tipo de atividade aceito no barema e os seus limites. */
    public record Tipo(
            UUID id,
            String descricao,
            String subcategoria,
            UUID unidadeId,
            String unidade,
            Integer valorPorRegistro,
            Integer maxUtilizacoes,
            Integer maximoTotal
    ) {}

    /** Total de tipos de atividade, somando todas as categorias. */
    public int totalTipos() {
        return categorias.stream().mapToInt(c -> c.tipos().size()).sum();
    }

    /**
     * As mesmas regras sem os nomes vindos do catálogo.
     *
     * Duas cópias são consideradas iguais quando têm o mesmo resultado
     * sobre a apuração: renomear uma categoria no catálogo não muda o
     * barema, e por isso não deve gerar uma nova versão.
     */
    public BaremaSnapshot semRotulos() {
        List<Categoria> cats = new ArrayList<>();
        for (Categoria c : categorias) {
            List<Tipo> tipos = c.tipos().stream()
                    .map(t -> new Tipo(t.id(), null, null, t.unidadeId(), null,
                            t.valorPorRegistro(), t.maxUtilizacoes(), t.maximoTotal()))
                    .toList();
            cats.add(new Categoria(c.id(), null, c.horasMaximas(), tipos));
        }
        return new BaremaSnapshot(nome, anoPpc, horasTotaisExigidas, minimoCategorias,
                codImportacao, cats);
    }

    /** Verdadeiro quando as duas cópias têm as mesmas regras. */
    public boolean mesmasRegras(BaremaSnapshot outro) {
        return outro != null && semRotulos().equals(outro.semRotulos());
    }
}
