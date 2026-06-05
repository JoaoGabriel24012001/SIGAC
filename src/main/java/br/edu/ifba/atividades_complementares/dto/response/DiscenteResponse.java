package br.edu.ifba.atividades_complementares.dto.response;

import br.edu.ifba.atividades_complementares.model.Discente;

import java.util.UUID;

public record DiscenteResponse(
        UUID id,
        String nome,
        String email,
        String matricula,
        String telefone,
        String barema
) {
    public static DiscenteResponse de(Discente discente) {
        return new DiscenteResponse(
                discente.getId(),
                discente.getNome(),
                discente.getEmail(),
                discente.getMatricula(),
                discente.getTelefone(),
                discente.getBarema() != null ? discente.getBarema().getNome() : null
        );
    }
}
