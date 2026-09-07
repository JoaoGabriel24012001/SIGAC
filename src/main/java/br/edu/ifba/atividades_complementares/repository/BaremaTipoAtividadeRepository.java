package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;

@Repository
public interface BaremaTipoAtividadeRepository extends JpaRepository<BaremaTipoAtividade, BaremaTipoAtividadeId> {

    List<BaremaTipoAtividade> findByBaremaId(UUID baremaId);

    /** Tipos do barema na ordem definida pelo coordenador. */
    List<BaremaTipoAtividade> findByBaremaIdOrderByOrdemExibicaoAsc(UUID baremaId);

    void deleteByBaremaIdAndTipoAtividadeId(UUID baremaId, UUID tipoAtividadeId);

    void deleteByBaremaId(UUID baremaId);

    boolean existsByTipoAtividadeId(UUID tipoAtividadeId);

    boolean existsByUnidadeId(UUID unidadeId);

    /**
     * Tipos do barema com tudo que a tela do discente precisa já carregado,
     * na ordem de exibição configurada. Evita N+1 e funciona com
     * open-in-view: false.
     */
    @Query("""
            SELECT bt FROM BaremaTipoAtividade bt
            JOIN FETCH bt.tipoAtividade t
            JOIN FETCH bt.unidade
            LEFT JOIN FETCH t.categoria
            LEFT JOIN FETCH t.subcategoria s
            LEFT JOIN FETCH s.categoria
            WHERE bt.barema.id = :baremaId
            ORDER BY bt.ordemExibicao ASC
            """)
    List<BaremaTipoAtividade> buscarDoBaremaComDetalhes(@Param("baremaId") UUID baremaId);
}
