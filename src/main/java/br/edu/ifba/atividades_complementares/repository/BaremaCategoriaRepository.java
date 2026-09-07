package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaCategoriaId;

@Repository
public interface BaremaCategoriaRepository extends JpaRepository<BaremaCategoria, BaremaCategoriaId> {

    List<BaremaCategoria> findByBaremaId(UUID baremaId);

    /** Categorias do barema na ordem definida pelo coordenador. */
    List<BaremaCategoria> findByBaremaIdOrderByOrdemExibicaoAsc(UUID baremaId);

    void deleteByBaremaIdAndCategoriaId(UUID baremaId, UUID categoriaId);

    void deleteByBaremaId(UUID baremaId);

    boolean existsByCategoriaId(UUID categoriaId);
}
