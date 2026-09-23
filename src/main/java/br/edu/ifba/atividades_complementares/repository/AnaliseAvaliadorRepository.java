package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;

@Repository
public interface AnaliseAvaliadorRepository extends JpaRepository<AnaliseAvaliador, UUID> {

    /** Participantes da análise, com o avaliador já carregado. */
    @Query("""
            SELECT a FROM AnaliseAvaliador a
            JOIN FETCH a.avaliador
            WHERE a.submissao.id = :submissaoId
            ORDER BY a.avaliador.nome ASC
            """)
    List<AnaliseAvaliador> listarDaSubmissao(@Param("submissaoId") UUID submissaoId);

    @Query("""
            SELECT a FROM AnaliseAvaliador a
            JOIN FETCH a.avaliador
            WHERE a.submissao.id = :submissaoId AND a.avaliador.id = :avaliadorId
            """)
    Optional<AnaliseAvaliador> buscarDoAvaliador(@Param("submissaoId") UUID submissaoId,
                                                 @Param("avaliadorId") UUID avaliadorId);

    long countBySubmissaoId(UUID submissaoId);

    /**
     * Reabre a análise dos demais participantes.
     *
     * Quando uma decisão muda depois de alguém ter assinado, aquela assinatura
     * se referia a um conjunto diferente. Quem fez a alteração não precisa
     * reassinar; os outros sim.
     */
    @Modifying
    @Query("""
            UPDATE AnaliseAvaliador a SET a.concluidaEm = NULL
            WHERE a.submissao.id = :submissaoId
              AND a.avaliador.id <> :autorId
              AND a.concluidaEm IS NOT NULL
              AND a.dispensadoEm IS NULL
            """)
    int reabrirDemais(@Param("submissaoId") UUID submissaoId,
                      @Param("autorId") UUID autorId);
}
