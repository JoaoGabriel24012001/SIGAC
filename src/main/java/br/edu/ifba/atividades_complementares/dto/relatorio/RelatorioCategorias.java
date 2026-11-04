package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;
import java.util.UUID;

/**
 * Aproveitamento por categoria do barema e uso de cada tipo de atividade.
 *
 * O índice de cada categoria é a parcela dos discentes do recorte que têm
 * ao menos uma atividade APROVADA nela. Categorias com índice baixo são as
 * que os discentes menos conseguem comprovar.
 *
 * O ranking de tipos mostra o que os discentes de fato registram: dentro
 * de cada categoria e no geral. Tipos que ninguém usa também aparecem — é
 * um sinal para a revisão do barema.
 */
public record RelatorioCategorias(
        UUID baremaId,
        String baremaNome,
        int discentes,
        int minimoCategorias,
        int comMinimoAtingido,
        List<Linha> linhas,
        Tipos tipos
) {

    public int getPercentualMinimoAtingido() {
        return Percentual.de(comMinimoAtingido, discentes);
    }

    public boolean isVazio() {
        return linhas.isEmpty();
    }

    public record Linha(
            String categoria,
            int ordem,
            int teto,
            int discentes,
            int discentesComAprovada,
            int discentesNoTeto,
            int atividades,
            int aprovadas,
            int rejeitadas,
            int emAnalise,
            int horasAproveitadas,
            boolean menorIndice,
            UUID categoriaId,
            int tiposNoBarema,
            int tiposUsados,
            LinhaTipo tipoMaisUsado
    ) {
        /** Discentes com atividade aprovada na categoria, sobre o recorte. */
        public int getIndice() {
            return Percentual.de(discentesComAprovada, discentes);
        }

        /** Aprovadas sobre as já decididas (aprovadas e rejeitadas). */
        public int getTaxaAprovacao() {
            return Percentual.de(aprovadas, aprovadas + rejeitadas);
        }

        public boolean isTemDecisoes() {
            return aprovadas + rejeitadas > 0;
        }

        /** Horas aproveitadas por discente do recorte. */
        public int getMediaHoras() {
            return Percentual.media(horasAproveitadas, discentes);
        }

        /** A mesma linha, marcada como a de menor índice. */
        public Linha comDestaque() {
            return new Linha(categoria, ordem, teto, discentes, discentesComAprovada,
                    discentesNoTeto, atividades, aprovadas, rejeitadas, emAnalise,
                    horasAproveitadas, true, categoriaId, tiposNoBarema, tiposUsados, tipoMaisUsado);
        }
    }

    /**
     * Ranking dos tipos de atividade no recorte.
     *
     * @param linhas           tipos que passam nos filtros, já ordenados (todos; a tela pagina)
     * @param tiposNoBarema    tipos vinculados ao barema, sem filtro
     * @param tiposUsados      desses, quantos têm ao menos um registro no recorte
     * @param registros        atividades registradas no recorte, de todos os tipos
     * @param categoriaFiltrada nome da categoria escolhida, ou nulo (todas)
     * @param maisUsado        o tipo com mais registros no recorte, ou nulo
     * @param empatados        outros tipos com o mesmo número de registros do mais usado
     */
    public record Tipos(
            List<LinhaTipo> linhas,
            int tiposNoBarema,
            int tiposUsados,
            int registros,
            String categoriaFiltrada,
            LinhaTipo maisUsado,
            int empatados
    ) {
        public static Tipos vazio() {
            return new Tipos(List.of(), 0, 0, 0, null, null, 0);
        }

        public int getTiposSemUso() {
            return tiposNoBarema - tiposUsados;
        }

        public int getPercentualUsados() {
            return Percentual.de(tiposUsados, tiposNoBarema);
        }
    }

    /**
     * Uso de um tipo de atividade.
     *
     * @param noBarema           falso para tipos que já saíram do barema mas ainda têm registros
     * @param registros          atividades registradas com este tipo (qualquer situação)
     * @param utilizacoes        soma das quantidades informadas nessas atividades
     * @param discentes          discentes diferentes que registraram o tipo
     * @param discentesNoLimite  discentes que já usaram todas as utilizações permitidas
     * @param horasAprovadas     horas das atividades aprovadas, antes do teto da categoria
     * @param registrosDaCategoria atividades registradas na categoria, para a participação
     * @param posicaoGeral       posição pelo número de registros entre todos os tipos
     * @param posicaoNaCategoria posição pelo número de registros dentro da categoria
     */
    public record LinhaTipo(
            UUID tipoId,
            String descricao,
            String subcategoria,
            UUID categoriaId,
            String categoria,
            int categoriaOrdem,
            int ordemNoBarema,
            String unidade,
            int valorPorRegistro,
            int maxUtilizacoes,
            boolean noBarema,
            int registros,
            int utilizacoes,
            int discentes,
            int discentesNoLimite,
            int aprovadas,
            int rejeitadas,
            int pendentes,
            int horasAprovadas,
            int registrosDaCategoria,
            int posicaoGeral,
            int posicaoNaCategoria
    ) {
        public boolean isSemUso() {
            return registros == 0;
        }

        /** Parcela das atividades da categoria que usaram este tipo. */
        public int getParticipacaoNaCategoria() {
            return Percentual.de(registros, registrosDaCategoria);
        }

        public int getTaxaAprovacao() {
            return Percentual.de(aprovadas, aprovadas + rejeitadas);
        }

        public boolean isTemDecisoes() {
            return aprovadas + rejeitadas > 0;
        }

        /** Nome com a subcategoria na frente, quando houver. */
        public String getNomeCompleto() {
            return subcategoria == null ? descricao : subcategoria + " › " + descricao;
        }
    }
}
