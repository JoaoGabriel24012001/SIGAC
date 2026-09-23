package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;

@Repository
public interface ComprovanteRepository extends JpaRepository<Comprovante, UUID> {

    /** Um comprovante do próprio discente (garante a posse na consulta). */
    @Query("""
            SELECT c FROM Comprovante c
            JOIN FETCH c.registroAtividade r
            WHERE c.id = :id AND r.discente.id = :discenteId
            """)
    Optional<Comprovante> buscarDoDiscentePorId(@Param("id") UUID id,
                                                @Param("discenteId") UUID discenteId);

    /**
     * Todos os comprovantes das atividades de um discente, com o registro e
     * o tipo já carregados (o projeto roda com open-in-view: false).
     */
    @Query("""
            SELECT c FROM Comprovante c
            JOIN FETCH c.registroAtividade r
            JOIN FETCH r.tipoAtividade t
            LEFT JOIN FETCH t.categoria
            LEFT JOIN FETCH t.subcategoria s
            LEFT JOIN FETCH s.categoria
            LEFT JOIN FETCH c.avaliadoPor
            WHERE r.discente.id = :discenteId
            ORDER BY r.dataInicio ASC, c.nomeOriginal ASC
            """)
    List<Comprovante> listarDoDiscente(@Param("discenteId") UUID discenteId);

    /** Um comprovante com o registro carregado, para a triagem. */
    @Query("""
            SELECT c FROM Comprovante c
            JOIN FETCH c.registroAtividade r
            WHERE c.id = :id
            """)
    Optional<Comprovante> buscarComRegistro(@Param("id") UUID id);

    long countByRegistroAtividadeDiscenteIdAndStatus(UUID discenteId, StatusComprovante status);
}
