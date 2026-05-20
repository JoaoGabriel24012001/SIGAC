package br.edu.ifba.atividades_complementares.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Para criar um tipo de atividade, exatamente um dos dois IDs
 * (categoriaId ou subcategoriaId) deve ser informado.
 * Essa regra é validada no service.
 */
public record TipoAtividadeRequest(

        UUID categoriaId,

        UUID subcategoriaId,

        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 255, message = "Descrição deve ter no máximo 255 caracteres")
        String descricao
) {}
