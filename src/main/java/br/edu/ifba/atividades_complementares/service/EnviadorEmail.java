package br.edu.ifba.atividades_complementares.service;

/**
 * Contrato de envio de e-mail.
 *
 * A aplicação depende apenas desta interface. Trocar o provedor — de SMTP
 * do Google para o SMTP institucional, por exemplo — não exige alteração
 * em nenhuma regra de negócio.
 */
public interface EnviadorEmail {

    /**
     * Envia uma mensagem em HTML.
     *
     * @throws RuntimeException se o envio falhar; o chamador decide se
     *         registra a falha para nova tentativa ou propaga o erro.
     */
    void enviar(String destinatario, String assunto, String corpoHtml);
}
