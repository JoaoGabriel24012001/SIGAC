package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.time.LocalDateTime;

/** Um avaliador da comissão de uma submissão e a situação da sua análise. */
public record MembroComissao(
        String nome,
        LocalDateTime concluidaEm,
        LocalDateTime dispensadoEm,
        String motivoDispensa
) {
    public boolean isConcluida() {
        return concluidaEm != null;
    }

    public boolean isDispensado() {
        return dispensadoEm != null;
    }

    public boolean isPendente() {
        return concluidaEm == null && dispensadoEm == null;
    }

    /** Situação em texto, para a planilha. */
    public String getSituacao() {
        if (isDispensado()) return "dispensado";
        if (isConcluida()) return "concluiu";
        return "pendente";
    }
}
