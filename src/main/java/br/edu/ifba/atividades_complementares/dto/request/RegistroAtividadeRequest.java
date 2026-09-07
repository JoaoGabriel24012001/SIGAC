package br.edu.ifba.atividades_complementares.dto.request;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Dados do formulário de registro de atividade.
 * Classe (não record) para o binding do Thymeleaf com th:object.
 */
@Getter
@Setter
@NoArgsConstructor
public class RegistroAtividadeRequest {

    @NotNull(message = "Selecione o tipo de atividade")
    private UUID tipoAtividadeId;

    @NotBlank(message = "Descreva a atividade realizada")
    @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
    private String descricao;

    @NotNull(message = "Informe a data de início")
    @PastOrPresent(message = "A data de início não pode estar no futuro")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    /**
     * Preenchida apenas quando a atividade se estendeu por um período.
     * A coerência com a data de início é verificada no serviço.
     */
    @PastOrPresent(message = "A data de término não pode estar no futuro")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;

    /**
     * Quantas utilizações do tipo o comprovante anexado representa.
     * O teto é o saldo restante no barema, validado no serviço.
     */
    @NotNull(message = "Informe a quantidade de utilizações")
    @Min(value = 1, message = "A quantidade de utilizações deve ser ao menos 1")
    private Integer quantidadeUtilizacoes = 1;
}
