package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;

@Repository
public interface SubmissaoRepository extends JpaRepository<Submissao, UUID> {

    /** Submissão em aberto do discente, se houver. */
    @Query("""
            SELECT s FROM Submissao s
            WHERE s.discente.id = :discenteId AND s.status IN :status
            ORDER BY s.criadoEm DESC
            LIMIT 1
            """)
    Optional<Submissao> buscarEmAberto(@Param("discenteId") UUID discenteId,
                                       @Param("status") List<StatusSubmissao> status);

    /** Histórico completo do discente, da mais recente para a mais antiga. */
    List<Submissao> findByDiscenteIdOrderByCriadoEmDesc(UUID discenteId);

    /**
     * Submissões para a equipe institucional, com o discente e o barema já
     * carregados (o projeto roda com open-in-view: false).
     */
    @Query("""
            SELECT s FROM Submissao s
            JOIN FETCH s.discente d
            LEFT JOIN FETCH d.barema
            WHERE (:status IS NULL OR s.status = :status)
            ORDER BY s.criadoEm ASC
            """)
    List<Submissao> listarParaAnalise(@Param("status") StatusSubmissao status);

    long countByStatusIn(List<StatusSubmissao> status);
}
