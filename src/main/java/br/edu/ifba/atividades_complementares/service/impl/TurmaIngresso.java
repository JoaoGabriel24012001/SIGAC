package br.edu.ifba.atividades_complementares.service.impl;

import java.time.LocalDate;
import java.time.Year;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.edu.ifba.atividades_complementares.dto.relatorio.FiltroRelatorio;
import br.edu.ifba.atividades_complementares.model.Discente;

/**
 * Identifica a turma de ingresso do discente, no formato "2021.1".
 *
 * A fonte principal é a própria matrícula: no SUAP ela começa pelo ano e
 * pelo período letivo de ingresso (202111190007 = 2021, período 1, curso
 * 119, sequencial 0007). Quando a matrícula não segue esse padrão, usa-se a
 * data de matrícula importada da planilha — de janeiro a junho, primeiro
 * período; de julho em diante, segundo.
 */
public final class TurmaIngresso {

    /** Código usado nos filtros para quem não tem turma identificável. */
    public static final String SEM_TURMA = FiltroRelatorio.SEM;

    /** Ano (4 dígitos), período (1 ou 2) e ao menos mais três dígitos. */
    private static final Pattern PADRAO_SUAP = Pattern.compile("^(\\d{4})([12])\\d{3,}$");

    private static final int PRIMEIRO_ANO_VALIDO = 1990;

    /** Mais recentes primeiro; a turma não identificada vai para o fim. */
    public static final Comparator<String> MAIS_RECENTE_PRIMEIRO = (a, b) -> {
        if (a.equals(b)) return 0;
        if (SEM_TURMA.equals(a)) return 1;
        if (SEM_TURMA.equals(b)) return -1;
        return b.compareTo(a);
    };

    private TurmaIngresso() {
    }

    /** Turma do discente, ou {@link #SEM_TURMA} quando não há como saber. */
    public static String de(Discente discente) {
        String pelaMatricula = pelaMatricula(discente.getMatricula());
        if (pelaMatricula != null) {
            return pelaMatricula;
        }
        LocalDate data = discente.getDataMatricula();
        if (data != null) {
            return data.getYear() + "." + (data.getMonthValue() <= 6 ? 1 : 2);
        }
        return SEM_TURMA;
    }

    static String pelaMatricula(String matricula) {
        if (matricula == null) return null;
        Matcher m = PADRAO_SUAP.matcher(matricula.trim());
        if (!m.matches()) return null;

        int ano = Integer.parseInt(m.group(1));
        if (ano < PRIMEIRO_ANO_VALIDO || ano > Year.now().getValue() + 1) {
            return null;
        }
        return ano + "." + m.group(2);
    }
}
