package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Discente;

@Repository
public interface DiscenteRepository extends JpaRepository<Discente, UUID> {

    @EntityGraph(attributePaths = {"barema"})
    Optional<Discente> findByEmail(String email);

    Optional<Discente> findByMatricula(String matricula);

    boolean existsByEmail(String email);

    boolean existsByMatricula(String matricula);

    /**
     * Busca discentes por nome, matrícula OU e-mail (parcial, case-insensitive).
     * Termo vazio retorna todos. Carrega o barema junto (LEFT JOIN FETCH)
     * para evitar lazy loading ao montar a resposta — inclusive quando o
     * barema é nulo (discente pré-importado).
     */
    @Query("""
            SELECT d FROM Discente d
            LEFT JOIN FETCH d.barema
            WHERE :termo = ''
               OR LOWER(d.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
               OR LOWER(d.matricula) LIKE LOWER(CONCAT('%', :termo, '%'))
               OR (d.email IS NOT NULL AND LOWER(d.email) LIKE LOWER(CONCAT('%', :termo, '%')))
            ORDER BY d.nome ASC
            """)
    List<Discente> buscarPorTermo(@Param("termo") String termo);

    /** Discentes vinculados ao barema. */
    long countByBaremaId(UUID baremaId);

    /** Quantidade de discentes por barema, para a listagem de baremas. */
    @Query("""
            SELECT d.barema.id, COUNT(d) FROM Discente d
            WHERE d.barema IS NOT NULL
            GROUP BY d.barema.id
            """)
    List<Object[]> contarPorBarema();
}
