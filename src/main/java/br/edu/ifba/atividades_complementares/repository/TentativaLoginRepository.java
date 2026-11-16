package br.edu.ifba.atividades_complementares.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.TentativaLogin;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import jakarta.persistence.LockModeType;

@Repository
public interface TentativaLoginRepository extends JpaRepository<TentativaLogin, UUID> {

    Optional<TentativaLogin> findByTipoContaAndIdentificador(TipoConta tipoConta, String identificador);

    /**
     * Cria a linha do identificador se ela ainda não existir.
     *
     * É uma inserção atômica no banco: duas tentativas simultâneas para o
     * mesmo e-mail não geram duas linhas nem erro de unicidade. Depois dela,
     * {@link #buscarParaAtualizar} sempre encontra o registro.
     */
    @Modifying
    @Query(value = """
            INSERT INTO tentativa_login
                   (id, tipo_conta, identificador, falhas, criado_em, atualizado_em)
            VALUES (:id, :tipo, :identificador, 0, :agora, :agora)
            ON CONFLICT (tipo_conta, identificador) DO NOTHING
            """, nativeQuery = true)
    int garantirRegistro(@Param("id") UUID id,
                         @Param("tipo") String tipo,
                         @Param("identificador") String identificador,
                         @Param("agora") LocalDateTime agora);

    /**
     * Carrega o registro travando a linha até o fim da transação, para que
     * tentativas simultâneas sejam contadas uma a uma.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t FROM TentativaLogin t
            WHERE t.tipoConta = :tipo AND t.identificador = :identificador
            """)
    Optional<TentativaLogin> buscarParaAtualizar(@Param("tipo") TipoConta tipo,
                                                 @Param("identificador") String identificador);

    @Modifying
    @Query("""
            DELETE FROM TentativaLogin t
            WHERE t.tipoConta = :tipo AND t.identificador = :identificador
            """)
    int remover(@Param("tipo") TipoConta tipo, @Param("identificador") String identificador);

    /** Identificadores com bloqueio em vigor, para a tela de gestão. */
    @Query("""
            SELECT t FROM TentativaLogin t
            WHERE t.tipoConta = :tipo AND t.bloqueadoAte > :agora
            """)
    List<TentativaLogin> buscarBloqueadas(@Param("tipo") TipoConta tipo,
                                          @Param("agora") LocalDateTime agora);

    /**
     * Remove registros que já não influenciam nada: sem bloqueio em vigor e
     * sem falha desde a data-limite.
     */
    @Modifying
    @Query("""
            DELETE FROM TentativaLogin t
            WHERE (t.bloqueadoAte IS NULL OR t.bloqueadoAte < :agora)
              AND (t.ultimaFalhaEm IS NULL OR t.ultimaFalhaEm < :limite)
              AND t.atualizadoEm < :limite
            """)
    int removerAntigos(@Param("agora") LocalDateTime agora, @Param("limite") LocalDateTime limite);
}
