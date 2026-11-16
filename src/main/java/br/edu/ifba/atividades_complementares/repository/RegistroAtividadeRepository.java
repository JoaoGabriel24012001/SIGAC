package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;

@Repository
public interface RegistroAtividadeRepository extends JpaRepository<RegistroAtividade, UUID> {

    /**
     * Registros do discente, com tudo que as telas usam já carregado.
     *
     * O comprovante traz quem decidiu sobre ele na triagem: sem esse fetch,
     * montar o DTO dispararia uma consulta por comprovante.
     */
    @Query("""
            SELECT DISTINCT r FROM RegistroAtividade r
            JOIN FETCH r.tipoAtividade t
            LEFT JOIN FETCH t.categoria
            LEFT JOIN FETCH t.subcategoria s
            LEFT JOIN FETCH s.categoria
            LEFT JOIN FETCH r.comprovantes comp
            LEFT JOIN FETCH comp.avaliadoPor
            LEFT JOIN FETCH r.avaliadoPor
            LEFT JOIN FETCH r.corrigidoPor
            LEFT JOIN FETCH r.tipoAtividadeOriginal
            WHERE r.discente.id = :discenteId
            ORDER BY r.dataInicio DESC
            """)
    List<RegistroAtividade> buscarDoDiscente(@Param("discenteId") UUID discenteId);

    /** Um registro específico do discente (garante a posse na própria consulta). */
    @Query("""
            SELECT DISTINCT r FROM RegistroAtividade r
            JOIN FETCH r.tipoAtividade t
            LEFT JOIN FETCH t.categoria
            LEFT JOIN FETCH t.subcategoria s
            LEFT JOIN FETCH s.categoria
            LEFT JOIN FETCH r.comprovantes comp
            LEFT JOIN FETCH comp.avaliadoPor
            LEFT JOIN FETCH r.avaliadoPor
            LEFT JOIN FETCH r.corrigidoPor
            LEFT JOIN FETCH r.tipoAtividadeOriginal
            WHERE r.id = :id AND r.discente.id = :discenteId
            """)
    Optional<RegistroAtividade> buscarDoDiscentePorId(@Param("id") UUID id,
                                                      @Param("discenteId") UUID discenteId);

    /**
     * Utilizações já consumidas de um tipo pelo discente.
     * Soma as quantidades, e não a contagem de registros, porque um único
     * registro pode representar várias utilizações.
     */
    @Query("""
            SELECT COALESCE(SUM(r.quantidadeUtilizacoes), 0)
            FROM RegistroAtividade r
            WHERE r.discente.id = :discenteId
              AND r.tipoAtividade.id = :tipoAtividadeId
              AND r.status IN :status
            """)
    long somarUtilizacoes(@Param("discenteId") UUID discenteId,
                          @Param("tipoAtividadeId") UUID tipoAtividadeId,
                          @Param("status") List<StatusRegistro> status);

    /**
     * Mesma soma, desconsiderando um registro específico. Usada na edição e
     * na correção, para que o registro não bloqueie a si mesmo.
     */
    @Query("""
            SELECT COALESCE(SUM(r.quantidadeUtilizacoes), 0)
            FROM RegistroAtividade r
            WHERE r.discente.id = :discenteId
              AND r.tipoAtividade.id = :tipoAtividadeId
              AND r.status IN :status
              AND r.id <> :registroId
            """)
    long somarUtilizacoesExceto(@Param("discenteId") UUID discenteId,
                                @Param("tipoAtividadeId") UUID tipoAtividadeId,
                                @Param("status") List<StatusRegistro> status,
                                @Param("registroId") UUID registroId);

    /** Utilizações por tipo, para montar o saldo de todos de uma vez. */
    @Query("""
            SELECT r.tipoAtividade.id, COALESCE(SUM(r.quantidadeUtilizacoes), 0)
            FROM RegistroAtividade r
            WHERE r.discente.id = :discenteId AND r.status IN :status
            GROUP BY r.tipoAtividade.id
            """)
    List<Object[]> contarPorTipo(@Param("discenteId") UUID discenteId,
                                 @Param("status") List<StatusRegistro> status);

    /** Total de horas por status. */
    @Query("""
            SELECT COALESCE(SUM(r.valorComputado), 0)
            FROM RegistroAtividade r
            WHERE r.discente.id = :discenteId AND r.status = :status
            """)
    int somarValorPorStatus(@Param("discenteId") UUID discenteId,
                            @Param("status") StatusRegistro status);

    long countByDiscenteIdAndStatus(UUID discenteId, StatusRegistro status);

    /** Atividades registradas sob o barema, em qualquer situação. */
    long countByBaremaId(UUID baremaId);

    /** Verdadeiro se há atividade do barema na situação informada. */
    boolean existsByBaremaIdAndStatus(UUID baremaId, StatusRegistro status);
}
