package br.edu.ifba.atividades_complementares.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Consome a fila de notificações periodicamente.
 *
 * O intervalo curto mantém a entrega próxima do imediato, e o agendamento
 * garante que nada se perca em caso de reinício da aplicação: as mensagens
 * ficam gravadas até serem entregues ou esgotarem as tentativas.
 */
@Component
@ConditionalOnProperty(name = "app.email.processar-fila", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class ProcessadorNotificacoes {

    private final NotificacaoService notificacaoService;

    @Scheduled(fixedDelayString = "${app.email.intervalo-ms:30000}",
               initialDelayString = "${app.email.atraso-inicial-ms:15000}")
    public void processar() {
        try {
            int enviadas = notificacaoService.processarFila();
            if (enviadas > 0) {
                log.info("Fila de notificações: {} mensagem(ns) enviada(s).", enviadas);
            }
        } catch (Exception ex) {
            // Uma falha aqui não pode interromper o agendamento
            log.error("Erro ao processar a fila de notificações: {}", ex.getMessage());
        }
    }
}
