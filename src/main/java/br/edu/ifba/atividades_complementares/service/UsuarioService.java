package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.UsuarioCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioResponse;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

public interface UsuarioService {

    UsuarioResponse cadastrar(UsuarioCadastroRequest request, PerfilUsuario perfilSolicitante);

    UsuarioResponse buscarPorId(UUID id);

    UsuarioResponse buscarPorEmail(String email);

    List<UsuarioResponse> listarPorPerfil(PerfilUsuario perfil);
}
