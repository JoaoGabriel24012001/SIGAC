package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findBySiape(String siape);
    boolean existsByEmail(String email);
    boolean existsBySiape(String siape);
    List<Usuario> findByPerfil(PerfilUsuario perfil);
}
