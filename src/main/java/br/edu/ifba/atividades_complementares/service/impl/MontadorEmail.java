package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;

import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import lombok.RequiredArgsConstructor;

/**
 * Renderiza o corpo dos e-mails a partir de um único template parametrizado.
 *
 * O template não usa expressões de link do Thymeleaf: fora de uma requisição
 * web não há contexto para resolvê-las, então as URLs chegam prontas.
 */
@Component
@RequiredArgsConstructor
public class MontadorEmail {

    private static final String TEMPLATE = "email/notificacao";

    private final ITemplateEngine templateEngine;

    /**
     * @param titulo     cabeçalho da mensagem
     * @param saudacao   linha de abertura, normalmente com o nome da pessoa
     * @param paragrafos corpo da mensagem
     * @param rotuloBotao texto do botão; nulo omite o botão
     * @param urlBotao   destino do botão, já absoluto
     * @param rodape     observação final; pode ser nula
     */
    public String montar(String titulo, String saudacao, List<String> paragrafos,
                         String rotuloBotao, String urlBotao, String rodape) {
        Context contexto = new Context();
        contexto.setVariable("titulo", titulo);
        contexto.setVariable("saudacao", saudacao);
        contexto.setVariable("paragrafos", paragrafos == null ? List.of() : paragrafos);
        contexto.setVariable("rotuloBotao", rotuloBotao);
        contexto.setVariable("urlBotao", urlBotao);
        contexto.setVariable("rodape", rodape);
        return templateEngine.process(TEMPLATE, contexto);
    }
}
