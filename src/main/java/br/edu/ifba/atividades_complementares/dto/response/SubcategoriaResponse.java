package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Subcategoria;

public record SubcategoriaResponse(
        UUID id,
        UUID categoriaId,
        String categoriaNome,
        String nome
) {
    public static SubcategoriaResponse de(Subcategoria s) {
        return new SubcategoriaResponse(
                s.getId(),
                s.getCategoria().getId(),
                s.getCategoria().getNome(),
                s.getNome()
        );
    }
}
