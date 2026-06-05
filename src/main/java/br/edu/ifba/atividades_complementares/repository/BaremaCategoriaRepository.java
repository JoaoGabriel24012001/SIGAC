package br.edu.ifba.atividades_complementares.repository;

import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaCategoriaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BaremaCategoriaRepository extends JpaRepository<BaremaCategoria, BaremaCategoriaId> {

    List<BaremaCategoria> findByBaremaId(UUID baremaId);

    void deleteByBaremaIdAndCategoriaId(UUID baremaId, UUID categoriaId);

    boolean existsByCategoriaId(UUID categoriaId);
}
