package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Barema;

public record BaremaResponse(
        UUID id,
        String nome,
        Short anoPpc,
        Integer horasTotaisExigidas,
        UUID usuarioId,
        String usuarioNome
) {
    public static BaremaResponse de(Barema b) {
        return new BaremaResponse(
                b.getId(),
                b.getNome(),
                b.getAnoPpc(),
                b.getHorasTotaisExigidas(),
                b.getUsuario() != null ? b.getUsuario().getId() : null,
                b.getUsuario() != null ? b.getUsuario().getNome() : null
        );
    }
}
