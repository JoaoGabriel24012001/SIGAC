package br.edu.ifba.atividades_complementares.dto.response;

import java.util.List;

/**
 * Progresso do discente em relação ao seu barema.
 *
 * O total de horas respeita o teto de cada categoria: horas registradas
 * acima do limite de uma categoria não são contabilizadas na integralização.
 */
public record ProgressoBarema(
        String baremaNome,
        int horasCadastradas,
        int horasAproveitadas,
        int horasExigidas,
        int categoriasPontuadas,
        int minimoCategorias,
        int totalAtividades,
        List<ProgressoCategoria> categorias,
        List<String> pendencias
) {
    /** Verdadeiro quando o discente cumpre todos os requisitos do barema. */
    public boolean isRequisitosAtendidos() {
        return pendencias.isEmpty();
    }

    public int getHorasRestantes() {
        return Math.max(0, horasExigidas - horasAproveitadas);
    }

    public int getCategoriasRestantes() {
        return Math.max(0, minimoCategorias - categoriasPontuadas);
    }

    /** Percentual da carga horária exigida já cumprida, de 0 a 100. */
    public int getPercentual() {
        if (horasExigidas <= 0) return 0;
        return Math.min(100, horasAproveitadas * 100 / horasExigidas);
    }

    public boolean isTemExcedente() {
        return horasCadastradas > horasAproveitadas;
    }
}
