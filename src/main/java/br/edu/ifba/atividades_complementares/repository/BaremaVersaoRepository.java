package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.BaremaVersao;

@Repository
public interface BaremaVersaoRepository extends JpaRepository<BaremaVersao, UUID> {

    /** Versão mais recente do barema. */
    Optional<BaremaVersao> findTopByBaremaIdOrderByNumeroDesc(UUID baremaId);

    /** Histórico completo, da versão mais recente para a mais antiga. */
    @Query("""
            SELECT v FROM BaremaVersao v
            LEFT JOIN FETCH v.registradoPor
            WHERE v.barema.id = :baremaId
            ORDER BY v.numero DESC
            """)
    List<BaremaVersao> buscarHistorico(@Param("baremaId") UUID baremaId);

    /** Número da versão mais recente de cada barema que tem histórico. */
    @Query("""
            SELECT v.barema.id, MAX(v.numero) FROM BaremaVersao v
            GROUP BY v.barema.id
            """)
    List<Object[]> versaoAtualPorBarema();
}
