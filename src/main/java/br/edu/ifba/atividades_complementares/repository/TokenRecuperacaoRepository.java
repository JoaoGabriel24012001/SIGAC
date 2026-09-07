package br.edu.ifba.atividades_complementares.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.TokenRecuperacao;

@Repository
public interface TokenRecuperacaoRepository extends JpaRepository<TokenRecuperacao, UUID> {

    /** Busca pelo resumo, com o dono já carregado (open-in-view: false). */
    @Query("""
            SELECT t FROM TokenRecuperacao t
            LEFT JOIN FETCH t.discente
            LEFT JOIN FETCH t.usuario
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<TokenRecuperacao> buscarPorHash(@Param("tokenHash") String tokenHash);

    /** Quantos pedidos o discente fez desde o instante informado. */
    long countByDiscenteIdAndCriadoEmAfter(UUID discenteId, LocalDateTime desde);

    /** Quantos pedidos o usuário institucional fez desde o instante informado. */
    long countByUsuarioIdAndCriadoEmAfter(UUID usuarioId, LocalDateTime desde);

    /**
     * Invalida os tokens ainda abertos do discente. Ao pedir um novo link,
     * os anteriores deixam de funcionar.
     */
    @Modifying
    @Query("""
            UPDATE TokenRecuperacao t SET t.usadoEm = CURRENT_TIMESTAMP
            WHERE t.discente.id = :discenteId AND t.usadoEm IS NULL
            """)
    void invalidarDoDiscente(@Param("discenteId") UUID discenteId);

    @Modifying
    @Query("""
            UPDATE TokenRecuperacao t SET t.usadoEm = CURRENT_TIMESTAMP
            WHERE t.usuario.id = :usuarioId AND t.usadoEm IS NULL
            """)
    void invalidarDoUsuario(@Param("usuarioId") UUID usuarioId);
}
