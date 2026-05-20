package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.UnidadeTipoAtividade;

public record UnidadeTipoAtividadeResponse(
        UUID id,
        String descricao
) {
    public static UnidadeTipoAtividadeResponse de(UnidadeTipoAtividade u) {
        return new UnidadeTipoAtividadeResponse(u.getId(), u.getDescricao());
    }
}
