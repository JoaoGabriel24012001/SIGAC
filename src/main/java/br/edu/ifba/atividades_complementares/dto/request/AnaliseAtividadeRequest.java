package br.edu.ifba.atividades_complementares.dto.request;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.enums.AcaoAnalise;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Decisão do avaliador sobre uma atividade. */
@Getter
@Setter
@NoArgsConstructor
public class AnaliseAtividadeRequest {

    @NotNull(message = "Informe a decisão da análise")
    private UUID registroId;

    @NotNull(message = "Informe a decisão da análise")
    private AcaoAnalise acao;

    /** Obrigatória ao rejeitar ou devolver; validada no serviço. */
    @Size(max = 500, message = "A justificativa deve ter no máximo 500 caracteres")
    private String justificativa;
}
