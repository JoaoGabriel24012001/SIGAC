package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

/**
 * Um tipo de atividade que o discente pode registrar, já com o quanto ele
 * ainda pode usar. Alimenta a busca e os filtros da tela de atividades.
 */
public record TipoDisponivelResponse(
        UUID tipoAtividadeId,
        String descricao,
        String breadcrumb,
        UUID categoriaId,
        String categoriaNome,
        UUID subcategoriaId,
        String subcategoriaNome,
        String unidade,
        Integer valorPorRegistro,
        Integer maxUtilizacoes,
        long utilizacoesUsadas,
        Integer maximoTotal
) {
    public long getUtilizacoesRestantes() {
        return Math.max(0, maxUtilizacoes - utilizacoesUsadas);
    }

    public boolean isDisponivel() {
        return getUtilizacoesRestantes() > 0;
    }
}
