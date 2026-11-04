package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.ArrayList;
import java.util.List;

/**
 * Uma página de uma lista já calculada.
 *
 * Os relatórios apuram o recorte inteiro — os totais e os indicadores do
 * topo dependem de todos os discentes —, mas a tela só desenha a página
 * pedida. É o desenho da tabela, com centenas de linhas e barras de
 * progresso, que pesava no navegador. A exportação continua levando tudo.
 *
 * @param itens   as linhas desta página
 * @param numero  página atual, a partir de 1
 * @param tamanho linhas por página
 * @param total   linhas no recorte inteiro
 */
public record Pagina<T>(List<T> itens, int numero, int tamanho, int total) {

    /** Opções oferecidas na tela para a quantidade de linhas por página. */
    public static final List<Integer> TAMANHOS = List.of(25, 50, 100);

    public static final int TAMANHO_PADRAO = 25;

    /**
     * Recorta a lista. Página fora do intervalo (alguém editou a URL ou o
     * filtro encolheu o recorte) cai na mais próxima, em vez de vir vazia.
     */
    public static <T> Pagina<T> de(List<T> todos, int numero, int tamanho) {
        int tam = TAMANHOS.contains(tamanho) ? tamanho : TAMANHO_PADRAO;
        int total = todos.size();
        int paginas = Math.max(1, (total + tam - 1) / tam);
        int atual = Math.min(Math.max(numero, 1), paginas);
        int inicio = (atual - 1) * tam;
        int fim = Math.min(inicio + tam, total);
        return new Pagina<>(List.copyOf(todos.subList(inicio, fim)), atual, tam, total);
    }

    public int getTotalPaginas() {
        return Math.max(1, (total + tamanho - 1) / tamanho);
    }

    /** Posição (1..total) da primeira linha desta página; 0 se vazia. */
    public int getPrimeiro() {
        return total == 0 ? 0 : (numero - 1) * tamanho + 1;
    }

    /** Posição da última linha desta página. */
    public int getUltimo() {
        return Math.min(numero * tamanho, total);
    }

    public boolean isTemAnterior() {
        return numero > 1;
    }

    public boolean isTemProxima() {
        return numero < getTotalPaginas();
    }

    /** Só vale mostrar a navegação quando há mais de uma página. */
    public boolean isVariasPaginas() {
        return getTotalPaginas() > 1;
    }

    /**
     * Números a exibir na navegação: a primeira, a última e as vizinhas da
     * atual. Zero marca um salto ("…").
     */
    public List<Integer> getNumeros() {
        int ultima = getTotalPaginas();
        List<Integer> numeros = new ArrayList<>();
        int anterior = 0;
        for (int p = 1; p <= ultima; p++) {
            boolean mostrar = p == 1 || p == ultima || Math.abs(p - numero) <= 2;
            if (!mostrar) continue;
            if (anterior > 0 && p - anterior > 1) numeros.add(0);
            numeros.add(p);
            anterior = p;
        }
        return numeros;
    }

    /** As opções de linhas por página, para a tela. */
    public List<Integer> getTamanhos() {
        return TAMANHOS;
    }

    /** Escolher o tamanho só faz sentido quando o recorte passa da menor opção. */
    public boolean isMostrarTamanhos() {
        return total > TAMANHOS.get(0);
    }

    public boolean isVazia() {
        return itens.isEmpty();
    }
}
