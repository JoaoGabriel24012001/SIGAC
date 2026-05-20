package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.UnidadeTipoAtividade;

@Repository
public interface UnidadeTipoAtividadeRepository extends JpaRepository<UnidadeTipoAtividade, UUID> {

    Optional<UnidadeTipoAtividade> findByDescricao(String descricao);

    boolean existsByDescricao(String descricao);

    List<UnidadeTipoAtividade> findAllByOrderByDescricaoAsc();
}
