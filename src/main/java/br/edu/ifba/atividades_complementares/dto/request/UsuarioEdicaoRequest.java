package br.edu.ifba.atividades_complementares.dto.request;

import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Alteração do cadastro de um usuário institucional.
 *
 * A senha não entra aqui: quem esqueceu usa a recuperação por e-mail, o que
 * evita que o coordenador conheça a senha de outra pessoa.
 */
@Getter
@Setter
@NoArgsConstructor
public class UsuarioEdicaoRequest {

    @NotBlank(message = "Informe o nome")
    @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
    private String nome;

    @NotBlank(message = "Informe o e-mail")
    @Email(message = "Informe um e-mail válido")
    @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres")
    private String email;

    @NotBlank(message = "Informe o SIAPE")
    @Size(max = 20, message = "O SIAPE deve ter no máximo 20 caracteres")
    private String siape;

    @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
    private String telefone;

    @NotNull(message = "Selecione o perfil")
    private PerfilUsuario perfil;
}
