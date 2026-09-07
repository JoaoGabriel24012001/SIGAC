package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

/**
 * Situação do discente em uma categoria do barema.
 *
 * horasCadastradas é a soma dos registros; horasAproveitadas é essa soma
 * limitada ao teto da categoria. Quando a primeira supera a segunda, o
 * excedente não conta para a integralização.
 */
public record ProgressoCategoria(
        UUID categoriaId,
        String nome,
        int horasCadastradas,
        int horasAproveitadas,
        int horasMaximas,
        int totalAtividades
) {
    public boolean isPontuada() {
        return horasAproveitadas > 0;
    }

    public boolean isTetoAtingido() {
        return horasAproveitadas >= horasMaximas;
    }

    public boolean isTemExcedente() {
        return horasCadastradas > horasAproveitadas;
    }

    public int getExcedente() {
        return Math.max(0, horasCadastradas - horasAproveitadas);
    }

    /** Percentual do teto da categoria já preenchido, de 0 a 100. */
    public int getPercentual() {
        if (horasMaximas <= 0) return 0;
        return Math.min(100, horasAproveitadas * 100 / horasMaximas);
    }
}
