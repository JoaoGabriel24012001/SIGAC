package br.edu.ifba.atividades_complementares.service.impl;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import br.edu.ifba.atividades_complementares.service.EnviadorEmail;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Envio por SMTP, usando o JavaMailSender configurado pelo Spring Boot.
 *
 * Ativado apenas quando app.email.habilitado=true. Sem isso, entra em cena
 * o EnviadorEmailLog, o que permite desenvolver sem servidor de e-mail.
 */
@Service
@ConditionalOnProperty(name = "app.email.habilitado", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class EnviadorEmailSmtp implements EnviadorEmail {

    private final JavaMailSender mailSender;

    /**
     * O remetente precisa coincidir com a conta autenticada no SMTP do
     * Google, ou com um alias verificado nela. Endereços divergentes são
     * reescritos silenciosamente pelo Gmail.
     */
    @Value("${app.email.remetente}")
    private String remetente;

    @Value("${app.email.nome-remetente:IFBA - Atividades Complementares}")
    private String nomeRemetente;

    @Override
    public void enviar(String destinatario, String assunto, String corpoHtml) {
        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper ajudante = new MimeMessageHelper(
                    mensagem, false, StandardCharsets.UTF_8.name());

            ajudante.setFrom(remetente, nomeRemetente);
            ajudante.setTo(destinatario);
            ajudante.setSubject(assunto);
            ajudante.setText(corpoHtml, true);   // true = conteúdo HTML

            mailSender.send(mensagem);
            log.debug("E-mail enviado para {}", destinatario);

        } catch (Exception ex) {
            log.warn("Falha ao enviar e-mail para {}: {}", destinatario, ex.getMessage());
            throw new IllegalStateException("Falha no envio: " + ex.getMessage(), ex);
        }
    }
}
