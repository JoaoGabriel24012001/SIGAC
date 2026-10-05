package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;

/**
 * Um comprovante com o contexto da atividade a que pertence, para as telas
 * de pré-análise e conferência.
 */
public record ComprovanteTriagemResponse(
        UUID id,
        UUID registroId,
        String nomeOriginal,
        String tamanhoLegivel,
        String status,
        String statusDescricao,
        String observacao,
        String avaliadoPorNome,
        String tipoDescricao,
        String breadcrumb,
        UUID categoriaId,
        String categoriaNome,
        String descricaoAtividade,
        LocalDate dataInicio,
        LocalDate dataFim,
        int valorComputado
) {
    public static ComprovanteTriagemResponse de(Comprovante c) {
        RegistroAtividade r = c.getRegistroAtividade();
        TipoAtividade t = r.getTipoAtividade();
        boolean viaSub = t.getSubcategoria() != null;

        return new ComprovanteTriagemResponse(
                c.getId(),
                r.getId(),
                c.getNomeOriginal(),
                formatarTamanho(c.getTamanhoBytes()),
                c.getStatus().name(),
                c.getStatus().getDescricao(),
                c.getObservacao(),
                c.getAvaliadoPor() != null ? c.getAvaliadoPor().getNome() : null,
                t.getDescricao(),
                t.getBreadcrumb(),
                viaSub ? t.getSubcategoria().getCategoria().getId()
                       : (t.getCategoria() != null ? t.getCategoria().getId() : null),
                viaSub ? t.getSubcategoria().getCategoria().getNome()
                       : (t.getCategoria() != null ? t.getCategoria().getNome() : null),
                r.getDescricao(),
                r.getDataInicio(),
                r.getDataFim(),
                r.getValorComputado() == null ? 0 : r.getValorComputado()
        );
    }

    public boolean isPeriodo() {
        return dataFim != null;
    }

    public boolean isPendente() {
        return "PENDENTE".equals(status);
    }

    public boolean isConferido() {
        return "CONFERIDO".equals(status);
    }

    public boolean isEmConferencia() {
        return "EM_CONFERENCIA".equals(status);
    }

    public boolean isRejeitado() {
        return "REJEITADO".equals(status);
    }

    private static String formatarTamanho(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.0f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
