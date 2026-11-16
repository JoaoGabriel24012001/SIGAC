package br.edu.ifba.atividades_complementares.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Apaga periodicamente os registros de tentativas de login que já não
 * influenciam a contagem. Sem isso a tabela cresceria a cada e-mail digitado
 * errado na tela de acesso.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LimpezaTentativasLogin {

    private final BloqueioLoginService bloqueioLoginService;

    /** A cada seis horas; a primeira execução ocorre dez minutos após a partida. */
    @Scheduled(fixedDelay = 6 * 60 * 60 * 1000L, initialDelay = 10 * 60 * 1000L)
    public void limpar() {
        try {
            int removidos = bloqueioLoginService.removerAntigos();
            if (removidos > 0) {
                log.info("Tentativas de login antigas removidas: {}.", removidos);
            }
        } catch (Exception ex) {
            // Uma falha aqui não pode interromper o agendamento
            log.error("Erro ao limpar as tentativas de login: {}", ex.getMessage());
        }
    }
}
