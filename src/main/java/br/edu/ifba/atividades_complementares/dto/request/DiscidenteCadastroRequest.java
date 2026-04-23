package br.edu.ifba.atividades_complementares.dto.request;

import jakarta.validation.constraints.*;

import java.util.UUID;

public record DiscidenteCadastroRequest(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
        String nome,

        @NotBlank(message = "Email é obrigatório")
        @Email(message = "Email inválido")
        @Size(max = 150, message = "Email deve ter no máximo 150 caracteres")
        String email,

        @NotBlank(message = "Senha é obrigatória")
        @Size(min = 8, message = "Senha deve ter no mínimo 8 caracteres")
        String senha,

        @NotBlank(message = "Confirmação de senha é obrigatória")
        String confirmacaoSenha,

        @NotBlank(message = "Matrícula é obrigatória")
        @Size(max = 30, message = "Matrícula deve ter no máximo 30 caracteres")
        String matricula,

        @Size(max = 20, message = "Telefone deve ter no máximo 20 caracteres")
        String telefone,

        @NotNull(message = "Barema é obrigatório")
        UUID baremaId
) {}
