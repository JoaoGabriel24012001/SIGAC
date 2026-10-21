package br.edu.ifba.atividades_complementares.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.stereotype.Component;

import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import lombok.RequiredArgsConstructor;

/**
 * Confere um conjunto de atividades contra as exigências do barema.
 *
 * Existe como componente próprio porque a mesma conta é feita em vários
 * momentos com filtros diferentes: na triagem (atividades que ainda têm
 * comprovação), na análise e no parecer (atividades aprovadas) e nos
 * relatórios. Manter um único ponto de verdade evita que a tela mostre um
 * número e a decisão use outro.
 */
@Component
@RequiredArgsConstructor
public class ApuradorBarema {

    private final BaremaCategoriaRepository baremaCategoriaRepository;

    /** Ordem em que as categorias aparecem no barema. */
    private static final Comparator<BaremaCategoria> ORDEM_EXIBICAO =
            Comparator.comparingInt(bc -> bc.getOrdemExibicao() == null
                    ? Integer.MAX_VALUE : bc.getOrdemExibicao());

    /** Resultado da conferência contra o barema. */
    public record Resultado(
            int horas,
            int categorias,
            int horasExigidas,
            int minimoCategorias,
            List<String> pendencias,
            List<ParecerResponse.Categoria> detalhe,
            int totalAtividades
    ) {
        public boolean requisitosAtendidos() {
            return pendencias.isEmpty();
        }
    }

    /**
     * @param barema    barema do discente
     * @param registros todas as atividades dele
     * @param conta     quais atividades devem ser contabilizadas
     * @param rotuloVazio mensagem quando nenhuma atividade passa no filtro
     */
    public Resultado apurar(Barema barema,
                            List<RegistroAtividade> registros,
                            Predicate<RegistroAtividade> conta,
                            String rotuloVazio) {
        if (barema == null) {
            return semBarema();
        }
        return apurar(barema, categoriasDo(barema), registros, conta, rotuloVazio);
    }

    /** Categorias do barema, já na ordem de exibição. */
    public List<BaremaCategoria> categoriasDo(Barema barema) {
        List<BaremaCategoria> categorias =
                new ArrayList<>(baremaCategoriaRepository.findByBaremaId(barema.getId()));
        categorias.sort(ORDEM_EXIBICAO);
        return categorias;
    }

    /**
     * A mesma conferência, recebendo as categorias do barema já carregadas.
     *
     * Usada quando muitos discentes são apurados de uma vez, como nos
     * relatórios: as categorias são lidas uma vez por barema, e não uma vez
     * por discente. A regra é exatamente a mesma do método acima.
     */
    public Resultado apurar(Barema barema,
                            List<BaremaCategoria> categoriasDoBarema,
                            List<RegistroAtividade> registros,
                            Predicate<RegistroAtividade> conta,
                            String rotuloVazio) {
        if (barema == null) {
            return semBarema();
        }

        List<BaremaCategoria> categoriasBarema = new ArrayList<>(categoriasDoBarema);
        categoriasBarema.sort(ORDEM_EXIBICAO);

        Map<UUID, List<RegistroAtividade>> porCategoria = new LinkedHashMap<>();
        int totalAtividades = 0;

        for (RegistroAtividade r : registros) {
            if (!conta.test(r)) continue;
            UUID catId = categoriaDe(r.getTipoAtividade());
            if (catId == null) continue;
            porCategoria.computeIfAbsent(catId, k -> new ArrayList<>()).add(r);
            totalAtividades++;
        }

        List<ParecerResponse.Categoria> detalhe = new ArrayList<>();
        int horas = 0;
        int categorias = 0;

        for (BaremaCategoria bc : categoriasBarema) {
            UUID catId = bc.getCategoria().getId();
            List<RegistroAtividade> daCategoria = porCategoria.getOrDefault(catId, List.of());
            if (daCategoria.isEmpty()) continue;

            int computadas = daCategoria.stream()
                    .mapToInt(r -> r.getValorComputado() == null ? 0 : r.getValorComputado())
                    .sum();
            int teto = bc.getHorasMaximas() == null ? 0 : bc.getHorasMaximas();
            int aproveitadas = Math.min(computadas, teto);

            horas += aproveitadas;
            if (aproveitadas > 0) categorias++;

            List<ParecerResponse.Atividade> atividades = daCategoria.stream()
                    .sorted(Comparator.comparing(RegistroAtividade::getDataInicio))
                    .map(r -> new ParecerResponse.Atividade(
                            r.getTipoAtividade().getDescricao(),
                            r.getDescricao(),
                            r.getDataInicio(),
                            r.getDataFim(),
                            r.getQuantidadeUtilizacoes() == null ? 1 : r.getQuantidadeUtilizacoes(),
                            r.getValorComputado() == null ? 0 : r.getValorComputado(),
                            r.isCorrigido()))
                    .toList();

            detalhe.add(new ParecerResponse.Categoria(
                    bc.getCategoria().getNome(), computadas, aproveitadas, teto, atividades));
        }

        int exigidas = barema.getHorasTotaisExigidas() == null ? 0 : barema.getHorasTotaisExigidas();
        int minimo = barema.getMinimoCategorias() == null ? 0 : barema.getMinimoCategorias();

        List<String> pendencias = new ArrayList<>();
        if (totalAtividades == 0) {
            pendencias.add(rotuloVazio);
        }
        if (horas < exigidas) {
            pendencias.add("Faltam " + (exigidas - horas) + "h para completar as "
                    + exigidas + "h exigidas.");
        }
        if (categorias < minimo) {
            int faltam = minimo - categorias;
            pendencias.add("Faltam " + faltam
                    + " categoria(s) pontuada(s) para atingir o mínimo de " + minimo + ".");
        }

        return new Resultado(horas, categorias, exigidas, minimo,
                pendencias, detalhe, totalAtividades);
    }

    /** Categoria de um tipo: direta ou herdada da subcategoria. */
    public static UUID categoriaDe(TipoAtividade tipo) {
        if (tipo.getSubcategoria() != null) {
            return tipo.getSubcategoria().getCategoria().getId();
        }
        return tipo.getCategoria() != null ? tipo.getCategoria().getId() : null;
    }

    private static Resultado semBarema() {
        return new Resultado(0, 0, 0, 0,
                List.of("O discente não possui barema vinculado."), List.of(), 0);
    }
}
