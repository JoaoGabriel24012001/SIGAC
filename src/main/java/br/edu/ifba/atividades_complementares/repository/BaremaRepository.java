package br.edu.ifba.atividades_complementares.repository;

import br.edu.ifba.atividades_complementares.model.Barema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BaremaRepository extends JpaRepository<Barema, UUID> {
    Optional<Barema> findByAnoPpc(Short anoPpc);
    boolean existsByAnoPpc(Short anoPpc);
}
