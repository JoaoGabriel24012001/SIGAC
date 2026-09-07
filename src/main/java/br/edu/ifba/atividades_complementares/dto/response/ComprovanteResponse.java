package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Comprovante;

public record ComprovanteResponse(
        UUID id,
        String nomeOriginal,
        String tipoConteudo,
        long tamanhoBytes,
        String tamanhoLegivel
) {
    public static ComprovanteResponse de(Comprovante c) {
        return new ComprovanteResponse(
                c.getId(),
                c.getNomeOriginal(),
                c.getTipoConteudo(),
                c.getTamanhoBytes(),
                formatarTamanho(c.getTamanhoBytes())
        );
    }

    private static String formatarTamanho(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.0f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
