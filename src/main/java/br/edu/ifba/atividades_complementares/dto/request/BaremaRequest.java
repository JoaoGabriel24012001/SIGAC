package br.edu.ifba.atividades_complementares.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BaremaRequest(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        String nome,

        @NotNull(message = "Ano do PPC é obrigatório")
        @Min(value = 2000, message = "Ano do PPC deve ser igual ou superior a 2000")
        @Max(value = 2100, message = "Ano do PPC deve ser igual ou inferior a 2100")
        Short anoPpc,

        @NotNull(message = "Horas totais exigidas são obrigatórias")
        @Positive(message = "Horas totais exigidas devem ser maiores que zero")
        Integer horasTotaisExigidas
) {}
