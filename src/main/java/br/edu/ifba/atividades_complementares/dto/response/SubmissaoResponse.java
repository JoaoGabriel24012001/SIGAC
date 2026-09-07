package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Submissao;

public record SubmissaoResponse(
        UUID id,
        UUID discenteId,
        String discenteNome,
        String discenteMatricula,
        String baremaNome,
        String status,
        String statusDescricao,
        boolean emAberto,
        int horasNoEnvio,
        int categoriasNoEnvio,
        int totalAtividades,
        String observacao,
        LocalDateTime enviadaEm
) {
    public static SubmissaoResponse de(Submissao s) {
        var d = s.getDiscente();
        return new SubmissaoResponse(
                s.getId(),
                d.getId(),
                d.getNome(),
                d.getMatricula(),
                d.getBarema() != null ? d.getBarema().getNome() : null,
                s.getStatus().name(),
                s.getStatus().getDescricao(),
                s.getStatus().isEmAberto(),
                s.getHorasNoEnvio(),
                s.getCategoriasNoEnvio(),
                s.getTotalAtividades(),
                s.getObservacao(),
                s.getCriadoEm()
        );
    }
}
