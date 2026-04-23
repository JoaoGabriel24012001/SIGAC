package br.edu.ifba.atividades_complementares.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Discente;

@Repository
public interface DiscenteRepository extends JpaRepository<Discente, UUID> {
    @EntityGraph(attributePaths = {"barema"})
    Optional<Discente> findByEmail(String email);
    Optional<Discente> findByMatricula(String matricula);
    boolean existsByEmail(String email);
    boolean existsByMatricula(String matricula);
}
