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
     *
     * O filtro de perfil fica em consultas separadas porque "perfil" é um enum
     * nativo do PostgreSQL: um parâmetro nulo em ":perfil IS NULL" não tem tipo
     * e o banco rejeita ("could not determine data type of parameter").
     */
    default List<Usuario> buscarPorTermoEPerfil(String termo, PerfilUsuario perfil) {
        return (perfil == null)
                ? buscarPorTermo(termo)
                : buscarPorTermoComPerfil(termo, perfil);
    }

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:termo = '' OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR LOWER(u.email) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR u.siape LIKE CONCAT('%', :termo, '%'))
            ORDER BY u.nome ASC
            """)
    List<Usuario> buscarPorTermo(@Param("termo") String termo);

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:termo = '' OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR LOWER(u.email) LIKE LOWER(CONCAT('%', :termo, '%'))
                              OR u.siape LIKE CONCAT('%', :termo, '%'))
              AND u.perfil = :perfil
            ORDER BY u.nome ASC
            """)
    List<Usuario> buscarPorTermoComPerfil(@Param("termo") String termo,
                                          @Param("perfil") PerfilUsuario perfil);
}
