package br.edu.ifba.atividades_complementares.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Correção de um registro pelo avaliador.
 *
 * Permite reclassificar a atividade em outro tipo — e, por consequência,
 * em outra categoria — e ajustar a quantidade de utilizações. O valor em
 * horas é recalculado pelo serviço conforme o barema.
 */
@Getter
@Setter
@NoArgsConstructor
public class CorrecaoAtividadeRequest {

    @NotNull(message = "Informe o registro a corrigir")
    private UUID registroId;

    @NotNull(message = "Selecione o tipo de atividade")
    private UUID tipoAtividadeId;

    @NotNull(message = "Informe a quantidade de utilizações")
    @Min(value = 1, message = "A quantidade de utilizações deve ser ao menos 1")
    private Integer quantidadeUtilizacoes;

    @NotBlank(message = "Explique o motivo da correção")
    @Size(max = 500, message = "A justificativa deve ter no máximo 500 caracteres")
    private String justificativa;
}
