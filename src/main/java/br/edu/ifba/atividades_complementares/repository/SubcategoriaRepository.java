package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Subcategoria;

@Repository
public interface SubcategoriaRepository extends JpaRepository<Subcategoria, UUID> {

    Optional<Subcategoria> findByCategoriaIdAndNome(UUID categoriaId, String nome);

    boolean existsByCategoriaIdAndNome(UUID categoriaId, String nome);

    List<Subcategoria> findAllByOrderByCategoria_NomeAscNomeAsc();

    List<Subcategoria> findByCategoriaIdOrderByNomeAsc(UUID categoriaId);
}
