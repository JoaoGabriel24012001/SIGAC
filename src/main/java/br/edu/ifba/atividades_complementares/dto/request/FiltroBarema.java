package br.edu.ifba.atividades_complementares.dto.request;

import java.text.Normalizer;
import java.util.Locale;

import br.edu.ifba.atividades_complementares.model.Barema;

/**
 * Filtros da consulta de baremas (RF14): versão do PPC, situação e
 * identificação (parte do nome ou do código de importação).
 *
 * Valores ausentes ou inválidos na URL simplesmente não filtram.
 */
public record FiltroBarema(Short anoPpc, Boolean ativo, String termo) {

    public static final String ATIVO = "ATIVO";
    public static final String INATIVO = "INATIVO";

    public static FiltroBarema vazio() {
        return new FiltroBarema(null, null, null);
    }

    /** Monta o filtro a partir dos parâmetros da tela, sem lançar erro. */
    public static FiltroBarema de(String ano, String status, String termo) {
        Short anoPpc = null;
        if (ano != null && !ano.isBlank()) {
            try {
                anoPpc = Short.valueOf(ano.trim());
            } catch (NumberFormatException ignorado) {
                // ano inválido na URL: trata como "todos"
            }
        }
        Boolean ativo = null;
        if (ATIVO.equalsIgnoreCase(status)) {
            ativo = true;
        } else if (INATIVO.equalsIgnoreCase(status)) {
            ativo = false;
        }
        String t = (termo == null || termo.isBlank()) ? null : termo.trim();
        return new FiltroBarema(anoPpc, ativo, t);
    }

    public boolean isVazio() {
        return anoPpc == null && ativo == null && termo == null;
    }

    /** Valor para o seletor de situação da tela. */
    public String status() {
        if (ativo == null) return "";
        return ativo ? ATIVO : INATIVO;
    }

    public boolean aceita(Barema b) {
        if (anoPpc != null && !anoPpc.equals(b.getAnoPpc())) {
            return false;
        }
        if (ativo != null && ativo != b.isAtivo()) {
            return false;
        }
        if (termo != null) {
            String procurado = normalizar(termo);
            return normalizar(b.getNome()).contains(procurado)
                    || normalizar(b.getCodImportacao()).contains(procurado);
        }
        return true;
    }

    /** Minúsculas e sem acentos, para que "matematica" encontre "Matemática". */
    static String normalizar(String texto) {
        if (texto == null) return "";
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).trim();
    }
}
