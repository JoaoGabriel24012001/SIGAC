package br.edu.ifba.atividades_complementares.dto.response;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

/** Usuário institucional na tela de gestão. */
public record UsuarioListaResponse(
        UUID id,
        String nome,
        String email,
        String siape,
        String telefone,
        PerfilUsuario perfil,
        String perfilDescricao
) {
    public static UsuarioListaResponse de(Usuario u) {
        return new UsuarioListaResponse(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getSiape(),
                u.getTelefone(),
                u.getPerfil(),
                descricaoDe(u.getPerfil())
        );
    }

    public boolean isSuperAdmin() {
        return perfil == PerfilUsuario.SUPER_ADMIN;
    }

    public static String descricaoDe(PerfilUsuario perfil) {
        if (perfil == null) return "";
        return switch (perfil) {
            case SUPER_ADMIN -> "Administrador";
            case COORDENADOR -> "Coordenador";
            case AVALIADOR -> "Avaliador";
            case CONFERENTE -> "Conferente";
        };
    }
}
