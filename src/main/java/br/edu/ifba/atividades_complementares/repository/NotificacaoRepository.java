package br.edu.ifba.atividades_complementares.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.Notificacao;
import br.edu.ifba.atividades_complementares.model.enums.StatusNotificacao;

@Repository
public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {

    /**
     * Mensagens aguardando envio que ainda não esgotaram as tentativas,
     * da mais antiga para a mais recente. O Pageable limita o lote.
     */
    List<Notificacao> findByStatusAndTentativasLessThanOrderByCriadoEmAsc(
            StatusNotificacao status, Integer maxTentativas, Pageable pageable);

    long countByStatus(StatusNotificacao status);
}
