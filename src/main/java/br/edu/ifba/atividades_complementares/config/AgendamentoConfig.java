package br.edu.ifba.atividades_complementares.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita as tarefas agendadas, hoje usadas pelo processamento da fila
 * de notificações.
 */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
