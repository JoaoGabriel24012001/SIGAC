package br.edu.ifba.atividades_complementares.repository;

import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BaremaTipoAtividadeRepository extends JpaRepository<BaremaTipoAtividade, BaremaTipoAtividadeId> {

    List<BaremaTipoAtividade> findByBaremaId(UUID baremaId);

    void deleteByBaremaIdAndTipoAtividadeId(UUID baremaId, UUID tipoAtividadeId);

    boolean existsByTipoAtividadeId(UUID tipoAtividadeId);

    boolean existsByUnidadeId(UUID unidadeId);
}
