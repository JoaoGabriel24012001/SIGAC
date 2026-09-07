package br.edu.ifba.atividades_complementares.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import br.edu.ifba.atividades_complementares.service.EnviadorEmail;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementação que apenas registra a mensagem no log, sem entregar nada.
 *
 * É a padrão: enquanto app.email.habilitado não for true, o sistema funciona
 * por completo — inclusive a recuperação de senha, cujo link aparece no log
 * — sem depender de servidor de e-mail configurado.
 */
@Service
@ConditionalOnProperty(name = "app.email.habilitado", havingValue = "false", matchIfMissing = true)
@Slf4j
public class EnviadorEmailLog implements EnviadorEmail {

    @Override
    public void enviar(String destinatario, String assunto, String corpoHtml) {
        log.info("""

                ┌─────────────────────────────────────────────────────────────
                │ E-MAIL NÃO ENVIADO (app.email.habilitado=false)
                │ Para....: {}
                │ Assunto.: {}
                └─────────────────────────────────────────────────────────────
                {}
                """, destinatario, assunto, corpoHtml);
    }
}
