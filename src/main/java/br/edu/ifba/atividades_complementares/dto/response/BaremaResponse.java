package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Barema;

public record BaremaResponse(
        UUID id,
        String nome,
        Short anoPpc,
        Integer horasTotaisExigidas,
        Integer minimoCategorias,
        String codImportacao,
        UUID usuarioId,
        String usuarioNome,
        boolean ativo,
        LocalDateTime inativadoEm
) {
    public static BaremaResponse de(Barema b) {
        return new BaremaResponse(
                b.getId(),
                b.getNome(),
                b.getAnoPpc(),
                b.getHorasTotaisExigidas(),
                b.getMinimoCategorias(),
                b.getCodImportacao(),
                b.getUsuario() != null ? b.getUsuario().getId() : null,
                b.getUsuario() != null ? b.getUsuario().getNome() : null,
                b.isAtivo(),
                b.getInativadoEm()
        );
    }
}
