package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.response.UsuarioResponse;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(UUID id) {
        return usuarioRepository.findById(id)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", email));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarPorPerfil(PerfilUsuario perfil) {
        return usuarioRepository.findByPerfil(perfil)
                .stream()
                .map(UsuarioResponse::de)
                .toList();
    }
}
