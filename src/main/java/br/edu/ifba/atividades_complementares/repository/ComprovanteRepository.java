package br.edu.ifba.atividades_complementares.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Comprovante;

@Repository
public interface ComprovanteRepository extends JpaRepository<Comprovante, UUID> {

    /**
     * Busca o comprovante garantindo que ele pertence ao discente informado.
     * A checagem de posse vai na própria consulta: assim é impossível baixar
     * o comprovante de outro aluno trocando o id na URL.
     */
    @Query("""
            SELECT c FROM Comprovante c
            WHERE c.id = :id AND c.registroAtividade.discente.id = :discenteId
            """)
    Optional<Comprovante> buscarDoDiscentePorId(@Param("id") UUID id,
                                                @Param("discenteId") UUID discenteId);
}
