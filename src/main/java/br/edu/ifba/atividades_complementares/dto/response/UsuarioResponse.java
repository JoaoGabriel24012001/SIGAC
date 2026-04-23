package br.edu.ifba.atividades_complementares.dto.response;

import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        String nome,
        String email,
        String siape,
        String telefone,
        PerfilUsuario perfil
) {
    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getSiape(),
                usuario.getTelefone(),
                usuario.getPerfil()
        );
    }
}
