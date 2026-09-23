package br.edu.ifba.atividades_complementares.service.impl;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/**
 * Gera e normaliza o código de verificação impresso no parecer.
 *
 * O alfabeto exclui as letras I, L, O e U. As três primeiras se confundem
 * com 1 e 0 quando lidas de um papel; a última sai de fora por evitar que o
 * acaso forme palavras indesejadas. Quem digitar "O" no lugar de zero ainda
 * assim acerta, porque a normalização converte os casos ambíguos.
 */
@Component
public class GeradorCodigoVerificacao {

    /** Crockford Base32: dígitos e letras sem ambiguidade visual. */
    private static final String ALFABETO = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";

    private static final int TAMANHO = 12;
    private static final int TAMANHO_BLOCO = 4;

    private static final SecureRandom ALEATORIO = new SecureRandom();

    /**
     * Código de 12 caracteres, o que dá mais de 10^18 combinações — inviável
     * de adivinhar por tentativa.
     */
    public String gerar() {
        StringBuilder sb = new StringBuilder(TAMANHO);
        for (int i = 0; i < TAMANHO; i++) {
            sb.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    /**
     * Prepara o que a pessoa digitou para comparação: remove separadores,
     * converte para maiúsculas e resolve as confusões mais comuns de leitura.
     */
    public String normalizar(String informado) {
        if (informado == null) return "";
        String limpo = informado.toUpperCase()
                .replaceAll("[^0-9A-Z]", "");   // tira hífens, espaços e pontos
        return limpo
                .replace('I', '1')
                .replace('L', '1')
                .replace('O', '0')
                .replace('U', 'V');
    }

    /** Formata em blocos para facilitar a leitura no papel: XXXX-XXXX-XXXX. */
    public String formatar(String codigo) {
        if (codigo == null || codigo.isBlank()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < codigo.length(); i++) {
            if (i > 0 && i % TAMANHO_BLOCO == 0) sb.append('-');
            sb.append(codigo.charAt(i));
        }
        return sb.toString();
    }
}
