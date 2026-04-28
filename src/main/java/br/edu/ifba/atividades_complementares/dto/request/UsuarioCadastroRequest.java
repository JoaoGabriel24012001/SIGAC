package br.edu.ifba.atividades_complementares.dto.request;

import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioCadastroRequest(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150)
        String nome,

        @NotBlank(message = "Email é obrigatório")
        @Email(message = "Email inválido")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Senha é obrigatória")
        @Size(min = 8, message = "Senha deve ter no mínimo 8 caracteres")
        String senha,

        @NotBlank(message = "Confirmação de senha é obrigatória")
        String confirmacaoSenha,

        @NotBlank(message = "SIAPE é obrigatório")
        @Size(max = 20)
        String siape,

        @Size(max = 20)
        String telefone,

        @NotNull(message = "Perfil é obrigatório")
        PerfilUsuario perfil
) {}
