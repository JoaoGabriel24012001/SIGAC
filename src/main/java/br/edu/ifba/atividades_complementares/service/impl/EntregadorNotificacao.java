package br.edu.ifba.atividades_complementares.service.impl;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.model.Notificacao;
import br.edu.ifba.atividades_complementares.model.enums.StatusNotificacao;
import br.edu.ifba.atividades_complementares.repository.NotificacaoRepository;
import br.edu.ifba.atividades_complementares.service.EnviadorEmail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Entrega UMA notificação em transação independente.
 *
 * Por que um bean separado? Métodos @Transactional só surtem efeito quando
 * chamados de FORA do bean, através do proxy do Spring. Manter a entrega
 * numa classe distinta garante que cada mensagem tenha sua própria
 * transação: a falha de uma não desfaz o registro das demais nem impede
 * que as seguintes sejam processadas.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EntregadorNotificacao {

    private final NotificacaoRepository notificacaoRepository;
    private final EnviadorEmail enviadorEmail;

    @Value("${app.email.max-tentativas:5}")
    private int maxTentativas;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean entregar(UUID notificacaoId) {
        Notificacao n = notificacaoRepository.findById(notificacaoId).orElse(null);
        if (n == null || n.getStatus() != StatusNotificacao.PENDENTE) {
            return false;
        }

        try {
            enviadorEmail.enviar(n.getDestinatario(), n.getAssunto(), n.getCorpo());
            n.registrarSucesso();
            notificacaoRepository.save(n);
            return true;

        } catch (Exception ex) {
            n.registrarFalha(ex.getMessage(), maxTentativas);
            notificacaoRepository.save(n);
            log.warn("Notificação {} falhou na tentativa {} de {}: {}",
                    notificacaoId, n.getTentativas(), maxTentativas, ex.getMessage());
            return false;
        }
    }
}
