package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    /**
     * Busca por nome, e-mail ou SIAPE, com filtro opcional de perfil.
     * Termo vazio devolve todos.
     */
    @Query("""
            SELECT u FROM Usuario u
            WHERE (:termo = '' OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR LOWER(u.email) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR u.siape LIKE CONCAT('%', :termo, '%'))
              AND (:perfil IS NULL OR u.perfil = :perfil)
            ORDER BY u.nome ASC
            """)
    List<Usuario> buscarPorTermoEPerfil(@Param("termo") String termo,
                                        @Param("perfil") PerfilUsuario perfil);
}
