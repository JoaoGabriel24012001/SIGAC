package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Barema;

/** Uma linha da listagem de baremas (RF14). */
public record BaremaListaResponse(
        UUID id,
        String nome,
        Short anoPpc,
        Integer horasTotaisExigidas,
        Integer minimoCategorias,
        String codImportacao,
        String usuarioNome,
        boolean ativo,
        LocalDateTime inativadoEm,
        long discentesVinculados,
        Integer versaoAtual
) {
    public static BaremaListaResponse de(Barema b, long discentesVinculados, Integer versaoAtual) {
        return new BaremaListaResponse(
                b.getId(),
                b.getNome(),
                b.getAnoPpc(),
                b.getHorasTotaisExigidas(),
                b.getMinimoCategorias(),
                b.getCodImportacao(),
                b.getUsuario() != null ? b.getUsuario().getNome() : null,
                b.isAtivo(),
                b.getInativadoEm(),
                discentesVinculados,
                versaoAtual
        );
    }
}
