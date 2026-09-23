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

    /**
     * Consultas que alimentam telas carregam TODAS as associações exibidas.
     *
     * O projeto roda com open-in-view: false, e os controladores não são
     * transacionais — qualquer associação deixada preguiçosa estoura ao ser
     * lida na montagem do DTO.
     */

    /** Submissão em aberto do discente, se houver. */
    @Query("""
            SELECT s FROM Submissao s
            WHERE s.discente.id = :discenteId AND s.status IN :status
            ORDER BY s.criadoEm DESC
            LIMIT 1
            """)
    Optional<Submissao> buscarEmAberto(@Param("discenteId") UUID discenteId,
                                       @Param("status") List<StatusSubmissao> status);
     
    

    /**
     * Busca pelo código de verificação. Não precisa de fetch: a conferência
     * lê apenas a cópia gravada, sem tocar nas associações.
     */                                   
    @Query("SELECT s FROM Submissao s WHERE s.codigoVerificacao = :codigo")
    Optional<Submissao> buscarPorCodigoVerificacao(@Param("codigo") String codigo);

    /**
     * Submissão devolvida mais recente do discente, para que o reenvio
     * aproveite o mesmo registro em vez de criar outro.
     */
    @Query("""
            SELECT s FROM Submissao s
            WHERE s.discente.id = :discenteId AND s.status = :status
            ORDER BY s.criadoEm DESC
            LIMIT 1
            """)
    Optional<Submissao> buscarPorStatus(@Param("discenteId") UUID discenteId,
                                        @Param("status") StatusSubmissao status);

    /** Uma submissão com discente, barema e os responsáveis de cada etapa. */
    @Query("""
            SELECT s FROM Submissao s
            JOIN FETCH s.discente d
            LEFT JOIN FETCH d.barema
            LEFT JOIN FETCH s.preAnalisePor
            LEFT JOIN FETCH s.conferenciaPor
            LEFT JOIN FETCH s.analisadoPor
            WHERE s.id = :id
            """)
    Optional<Submissao> buscarComDiscente(@Param("id") UUID id);

    /**
     * Histórico do discente. Carrega os responsáveis porque a tela do aluno
     * também os exibe.
     */
    @Query("""
            SELECT s FROM Submissao s
            JOIN FETCH s.discente d
            LEFT JOIN FETCH d.barema
            LEFT JOIN FETCH s.preAnalisePor
            LEFT JOIN FETCH s.conferenciaPor
            LEFT JOIN FETCH s.analisadoPor
            WHERE s.discente.id = :discenteId
            ORDER BY s.criadoEm DESC
            """)
    List<Submissao> findByDiscenteIdOrderByCriadoEmDesc(@Param("discenteId") UUID discenteId);

    /** Relação para a equipe institucional. */
    @Query("""
            SELECT s FROM Submissao s
            JOIN FETCH s.discente d
            LEFT JOIN FETCH d.barema
            LEFT JOIN FETCH s.preAnalisePor
            LEFT JOIN FETCH s.conferenciaPor
            LEFT JOIN FETCH s.analisadoPor
            WHERE (:status IS NULL OR s.status = :status)
            ORDER BY s.criadoEm ASC
            """)
    List<Submissao> listarParaAnalise(@Param("status") StatusSubmissao status);

    long countByStatusIn(List<StatusSubmissao> status);

    
}
