package br.edu.ifba.atividades_complementares.exception;

import java.util.UUID;

/**
 * Tentativa de excluir um barema que tem discentes ou atividades vinculados
 * (RF13). A tela usa o identificador para oferecer a inativação no lugar.
 */
public class BaremaVinculadoException extends NegocioException {

    private final UUID baremaId;
    private final boolean ativo;

    public BaremaVinculadoException(UUID baremaId, String mensagem, boolean ativo) {
        super(mensagem);
        this.baremaId = baremaId;
        this.ativo = ativo;
    }

    public UUID getBaremaId() {
        return baremaId;
    }

    /** Verdadeiro se o barema ainda está ativo e, portanto, pode ser inativado. */
    public boolean isAtivo() {
        return ativo;
    }
}
