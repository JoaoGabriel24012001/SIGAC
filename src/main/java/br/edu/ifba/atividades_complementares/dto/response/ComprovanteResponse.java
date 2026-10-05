package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Comprovante;

public record ComprovanteResponse(
        UUID id,
        String nomeOriginal,
        String tipoConteudo,
        long tamanhoBytes,
        String tamanhoLegivel,
        String status,
        String statusDescricao,
        String observacao,
        String avaliadoPorNome,
        LocalDateTime avaliadoEm
) {
    public static ComprovanteResponse de(Comprovante c) {
        return new ComprovanteResponse(
                c.getId(),
                c.getNomeOriginal(),
                c.getTipoConteudo(),
                c.getTamanhoBytes(),
                formatarTamanho(c.getTamanhoBytes()),
                c.getStatus().name(),
                c.getStatus().getDescricao(),
                c.getObservacao(),
                c.getAvaliadoPor() != null ? c.getAvaliadoPor().getNome() : null,
                c.getAvaliadoEm()
        );
    }

    public boolean isRejeitado() {
        return "REJEITADO".equals(status);
    }

    public boolean isConferido() {
        return "CONFERIDO".equals(status);
    }

    public boolean isEmConferencia() {
        return "EM_CONFERENCIA".equals(status);
    }

    public boolean isPendente() {
        return "PENDENTE".equals(status);
    }

    /** Há decisão registrada a exibir. */
    public boolean isTemDecisao() {
        return avaliadoPorNome != null;
    }

    private static String formatarTamanho(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.0f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
