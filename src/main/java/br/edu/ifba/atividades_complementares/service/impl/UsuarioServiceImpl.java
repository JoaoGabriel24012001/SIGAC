package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.UsuarioCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioResponse;
import br.edu.ifba.atividades_complementares.exception.AcessoNegadoException;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.UsuarioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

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

    @Override
    @Transactional
    public UsuarioResponse cadastrar(UsuarioCadastroRequest request, PerfilUsuario perfilSolicitante) {
                
        // Regras de hierarquia
        if (perfilSolicitante == PerfilUsuario.SUPER_ADMIN
                && request.perfil() != PerfilUsuario.COORDENADOR) {
            throw new AcessoNegadoException(
                "Super Admin pode cadastrar apenas Coordenadores."
            );
        }

        if (perfilSolicitante == PerfilUsuario.COORDENADOR
                && request.perfil() == PerfilUsuario.SUPER_ADMIN) {
            throw new AcessoNegadoException(
                "Coordenador não pode cadastrar Super Admin."
            );
        }

        // Validações de unicidade
        if (!request.senha().equals(request.confirmacaoSenha())) {
            throw new NegocioException("As senhas não conferem.");
        }
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new NegocioException("Já existe um cadastro com este email.");
        }
        if (usuarioRepository.existsBySiape(request.siape())) {
            throw new NegocioException("Já existe um cadastro com este SIAPE.");
        }

        Usuario usuario = Usuario.builder()
                .nome(request.nome())
                .email(request.email())
                .senhaHash(passwordEncoder.encode(request.senha()))
                .siape(request.siape())
                .telefone(request.telefone())
                .perfil(request.perfil())
                .build();

        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }
}
