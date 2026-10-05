package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.UsuarioCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.request.UsuarioEdicaoRequest;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioListaResponse;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioResponse;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

public interface UsuarioService {

    UsuarioResponse cadastrar(UsuarioCadastroRequest request, PerfilUsuario perfilSolicitante);

    UsuarioResponse buscarPorId(UUID id);

    UsuarioResponse buscarPorEmail(String email);

    List<UsuarioResponse> listarPorPerfil(PerfilUsuario perfil);

    /** Usuários institucionais, filtrados por termo e perfil. */
    List<UsuarioListaResponse> listar(String termo, PerfilUsuario perfil);

    /**
     * Altera o cadastro de um usuário institucional.
     *
     * @param solicitante quem está fazendo a alteração; as regras de
     *                    hierarquia dependem dele
     */
    UsuarioResponse atualizar(UUID id, UsuarioEdicaoRequest request, Usuario solicitante);
}
