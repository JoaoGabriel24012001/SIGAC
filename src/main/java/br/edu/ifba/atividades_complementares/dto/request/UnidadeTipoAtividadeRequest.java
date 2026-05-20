package br.edu.ifba.atividades_complementares.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UnidadeTipoAtividadeRequest(

        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 100, message = "Descrição deve ter no máximo 100 caracteres")
        String descricao
) {}
