package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.BaremaSubcategoria;
import br.edu.ifba.atividades_complementares.model.BaremaSubcategoriaId;

@Repository
public interface BaremaSubcategoriaRepository extends JpaRepository<BaremaSubcategoria, BaremaSubcategoriaId> {

    List<BaremaSubcategoria> findByBaremaId(UUID baremaId);

    void deleteByBaremaIdAndSubcategoriaId(UUID baremaId, UUID subcategoriaId);

    void deleteByBaremaId(UUID baremaId);

    boolean existsBySubcategoriaId(UUID subcategoriaId);
}
