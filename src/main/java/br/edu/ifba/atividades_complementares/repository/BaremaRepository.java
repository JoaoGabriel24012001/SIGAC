package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Barema;

@Repository
public interface BaremaRepository extends JpaRepository<Barema, UUID> {

    Optional<Barema> findByAnoPpc(Short anoPpc);

    boolean existsByAnoPpc(Short anoPpc);

    List<Barema> findAllByOrderByAnoPpcDesc();

    List<Barema> findByUsuarioIdOrderByAnoPpcDesc(UUID usuarioId);

    Optional<Barema> findByCodImportacao(String codImportacao);
}
