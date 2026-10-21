package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;
import java.util.UUID;

/**
 * Aproveitamento por categoria do barema.
 *
 * O índice de cada categoria é a parcela dos discentes do recorte que têm
 * ao menos uma atividade APROVADA nela. Categorias com índice baixo são as
 * que os discentes menos conseguem comprovar.
 */
public record RelatorioCategorias(
        UUID baremaId,
        String baremaNome,
        int discentes,
        int minimoCategorias,
        int comMinimoAtingido,
        List<Linha> linhas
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
            boolean menorIndice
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
    }
}
