package br.edu.ifba.atividades_complementares.dto.relatorio;

/** Contas simples usadas pelos relatórios, sempre arredondadas para inteiro. */
public final class Percentual {

    private Percentual() {
    }

    /** Parte sobre o todo, de 0 a 100. Todo zero dá zero. */
    public static int de(int parte, int todo) {
        if (todo <= 0) return 0;
        return (int) Math.round(100.0 * parte / todo);
    }

    /** Mesma conta, limitada a 100 (progresso que pode ultrapassar a meta). */
    public static int limitado(int parte, int todo) {
        return Math.min(100, de(parte, todo));
    }

    /** Média inteira; sem itens, zero. */
    public static int media(long soma, int quantidade) {
        if (quantidade <= 0) return 0;
        return (int) Math.round((double) soma / quantidade);
    }
}
