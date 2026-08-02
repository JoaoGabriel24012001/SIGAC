package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;

@Repository
public interface BaremaTipoAtividadeRepository extends JpaRepository<BaremaTipoAtividade, BaremaTipoAtividadeId> {

    List<BaremaTipoAtividade> findByBaremaId(UUID baremaId);

    void deleteByBaremaIdAndTipoAtividadeId(UUID baremaId, UUID tipoAtividadeId);

    void deleteByBaremaId(UUID baremaId);

    boolean existsByTipoAtividadeId(UUID tipoAtividadeId);

    boolean existsByUnidadeId(UUID unidadeId);
}
