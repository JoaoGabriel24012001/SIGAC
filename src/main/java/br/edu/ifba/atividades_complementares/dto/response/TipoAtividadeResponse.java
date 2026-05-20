package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.TipoAtividade;

/**
 * Inclui o "breadcrumb" (caminho) para exibição na tela de configuração:
 * - "Cultural" se vinculado a uma categoria
 * - "Cultural › Cinema" se vinculado a uma subcategoria
 */
public record TipoAtividadeResponse(
        UUID id,
        String descricao,
        UUID categoriaId,
        UUID subcategoriaId,
        String breadcrumb
) {
    public static TipoAtividadeResponse de(TipoAtividade t) {
        String breadcrumb;
        UUID categoriaId = null;
        UUID subcategoriaId = null;

        if (t.getSubcategoria() != null) {
            var sub = t.getSubcategoria();
            subcategoriaId = sub.getId();
            categoriaId = sub.getCategoria().getId();
            breadcrumb = sub.getCategoria().getNome() + " › " + sub.getNome();
        } else {
            categoriaId = t.getCategoria().getId();
            breadcrumb = t.getCategoria().getNome();
        }

        return new TipoAtividadeResponse(
                t.getId(),
                t.getDescricao(),
                categoriaId,
                subcategoriaId,
                breadcrumb
        );
    }
}
