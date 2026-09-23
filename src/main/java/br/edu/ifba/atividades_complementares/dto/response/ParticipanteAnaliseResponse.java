package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;

/** Um avaliador e a situação da sua análise. */
public record ParticipanteAnaliseResponse(
        UUID avaliadorId,
        String nome,
        String perfil,
        LocalDateTime concluidaEm,
        LocalDateTime dispensadoEm,
        String motivoDispensa
) {
    public static ParticipanteAnaliseResponse de(AnaliseAvaliador a) {
        return new ParticipanteAnaliseResponse(
                a.getAvaliador().getId(),
                a.getAvaliador().getNome(),
                a.getAvaliador().getPerfil().name(),
                a.getConcluidaEm(),
                a.getDispensadoEm(),
                a.getMotivoDispensa()
        );
    }

    public boolean isConcluida() {
        return concluidaEm != null;
    }

    public boolean isDispensado() {
        return dispensadoEm != null;
    }

    public boolean isPendente() {
        return concluidaEm == null && dispensadoEm == null;
    }

    /** Rótulo do perfil para exibição. */
    public String getPerfilDescricao() {
        return switch (perfil) {
            case "COORDENADOR" -> "Coordenador";
            case "AVALIADOR" -> "Avaliador";
            case "CONFERENTE" -> "Conferente";
            case "SUPER_ADMIN" -> "Administrador";
            default -> perfil;
        };
    }
}
