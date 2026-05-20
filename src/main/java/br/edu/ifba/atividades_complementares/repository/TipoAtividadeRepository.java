package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.TipoAtividade;

@Repository
public interface TipoAtividadeRepository extends JpaRepository<TipoAtividade, UUID> {

    List<TipoAtividade> findAllByOrderByDescricaoAsc();

    List<TipoAtividade> findByCategoriaIdOrderByDescricaoAsc(UUID categoriaId);

    List<TipoAtividade> findBySubcategoriaIdOrderByDescricaoAsc(UUID subcategoriaId);
}
