package br.edu.ifba.atividades_complementares.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio da aplicação como componente injetável.
 *
 * Regras que dependem do tempo (como o bloqueio temporário de acesso)
 * recebem o relógio em vez de consultar a hora do sistema diretamente, o que
 * permite testá-las com um relógio fixo.
 */
@Configuration
public class RelogioConfig {

    @Bean
    public Clock relogio() {
        return Clock.systemDefaultZone();
    }
}
