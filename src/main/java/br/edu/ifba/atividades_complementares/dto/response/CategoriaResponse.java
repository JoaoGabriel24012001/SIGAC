package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Categoria;

public record CategoriaResponse(
        UUID id,
        String nome
) {
    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome());
    }
}
