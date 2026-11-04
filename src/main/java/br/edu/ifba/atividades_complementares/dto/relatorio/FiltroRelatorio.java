package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Parâmetros dos relatórios, recebidos pela URL.
 *
 * Todos chegam como texto e são lidos de forma tolerante: um valor que não
 * faz sentido (alguém editou a URL, por exemplo) é tratado como "sem
 * filtro", em vez de derrubar a página. Cada relatório usa apenas os
 * parâmetros que lhe dizem respeito.
 */
@Getter
@Setter
@NoArgsConstructor
public class FiltroRelatorio {

    /** Valor dos filtros que seleciona "sem barema", "sem turma", "sem submissão". */
    public static final String SEM = "SEM";

    /** Situação que agrupa as três etapas em andamento. */
    public static final String EM_ABERTO = "ABERTO";

    /** Rótulo de uma turma de ingresso ("2021.1"), inclusive a não identificada. */
    public static String rotuloTurma(String turma) {
        return (turma == null || SEM.equals(turma)) ? "Não identificada" : turma;
    }

    /** Papel de um usuário institucional numa submissão. */
    public enum Papel {
        QUALQUER("Qualquer etapa"),
        PRE_ANALISE("Pré-análise"),
        CONFERENCIA("Conferência"),
        COMISSAO("Comissão de análise"),
        COMISSAO_PENDENTE("Comissão — conclusão pendente"),
        ENCERRAMENTO("Encerramento da avaliação");

        private final String descricao;

        Papel(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }

    /** A qual data o período se refere, no relatório de submissões. */
    public enum Referencia {
        ENVIO("Envio"),
        ENCERRAMENTO("Encerramento");

        private final String descricao;

        Referencia(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }

    private String q;
    private String barema;
    private String turma;
    private String situacao;
    private String integralizacao;
    private String cadastro;
    private String usuario;
    private String papel;
    private String de;
    private String ate;
    private String referencia;
    private String perfil;
    private String ordem;

    /** Relatório de tipos de atividade: categoria, uso e ordenação. */
    private String categoria;
    private String uso;
    private String ordemTipos;

    /** Paginação das tabelas longas. */
    private String pagina;
    private String tamanho;

    // ────────────────────────────────────────────────────────────────────
    // Leitura dos valores
    // ────────────────────────────────────────────────────────────────────

    /** Termo de busca em minúsculas, ou vazio. */
    public String termo() {
        return q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    }

    public boolean baremaVazio() {
        return SEM.equals(barema);
    }

    /** Barema escolhido, ou nulo. */
    public UUID baremaId() {
        return uuid(barema);
    }

    /** Turma escolhida ("2021.1" ou SEM), ou nulo. */
    public String turmaEscolhida() {
        return vazio(turma) ? null : turma.trim();
    }

    /** Situação da submissão: SEM, ABERTO, o nome de um status, ou nulo. */
    public String situacaoEscolhida() {
        if (vazio(situacao)) return null;
        String s = situacao.trim().toUpperCase(Locale.ROOT);
        if (SEM.equals(s) || EM_ABERTO.equals(s)) return s;
        return statusValido(s) ? s : null;
    }

    public UUID usuarioId() {
        return uuid(usuario);
    }

    public Papel papelEscolhido() {
        if (vazio(papel)) return Papel.QUALQUER;
        try {
            return Papel.valueOf(papel.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return Papel.QUALQUER;
        }
    }

    public Referencia referenciaEscolhida() {
        if (vazio(referencia)) return Referencia.ENVIO;
        try {
            return Referencia.valueOf(referencia.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return Referencia.ENVIO;
        }
    }

    public PerfilUsuario perfilEscolhido() {
        if (vazio(perfil)) return null;
        try {
            PerfilUsuario p = PerfilUsuario.valueOf(perfil.trim().toUpperCase(Locale.ROOT));
            return p == PerfilUsuario.SUPER_ADMIN ? null : p;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** Primeiro dia do período (inclusivo), ou nulo. */
    public LocalDate dataInicial() {
        LocalDate i = data(de), f = data(ate);
        return (i != null && f != null && i.isAfter(f)) ? f : i;
    }

    /** Último dia do período (inclusivo), ou nulo. */
    public LocalDate dataFinal() {
        LocalDate i = data(de), f = data(ate);
        return (i != null && f != null && i.isAfter(f)) ? i : f;
    }

    public boolean temPeriodo() {
        return dataInicial() != null || dataFinal() != null;
    }

    /** Verdadeiro quando o instante cai dentro do período (sem período, sempre). */
    public boolean noPeriodo(LocalDateTime instante) {
        if (!temPeriodo()) return true;
        if (instante == null) return false;
        LocalDate dia = instante.toLocalDate();
        LocalDate i = dataInicial(), f = dataFinal();
        return (i == null || !dia.isBefore(i)) && (f == null || !dia.isAfter(f));
    }

    /** Início do período para consultas; sem data inicial, um passado remoto. */
    public LocalDateTime inicioConsulta() {
        LocalDate i = dataInicial();
        return i == null ? LocalDateTime.of(1900, 1, 1, 0, 0) : i.atStartOfDay();
    }

    /** Fim do período (exclusivo) para consultas; sem data final, um futuro remoto. */
    public LocalDateTime fimConsulta() {
        LocalDate f = dataFinal();
        return f == null ? LocalDateTime.of(3000, 1, 1, 0, 0) : f.plusDays(1).atStartOfDay();
    }

    /** Categoria escolhida no ranking de tipos, ou nulo (todas). */
    public UUID categoriaId() {
        return uuid(categoria);
    }

    /** COM (só tipos usados), SEM (nunca usados) ou nulo (todos). */
    public String usoEscolhido() {
        if (vazio(uso)) return null;
        String u = uso.trim().toUpperCase(Locale.ROOT);
        return ("COM".equals(u) || SEM.equals(u)) ? u : null;
    }

    /** Critério do ranking de tipos: registros (padrão), discentes, horas ou barema. */
    public String ordemTiposEscolhida() {
        if (vazio(ordemTipos)) return "registros";
        String o = ordemTipos.trim().toLowerCase(Locale.ROOT);
        return switch (o) {
            case "discentes", "horas", "barema" -> o;
            default -> "registros";
        };
    }

    /** Página pedida, a partir de 1. */
    public int paginaEscolhida() {
        return inteiro(pagina, 1);
    }

    /** Linhas por página; valores fora das opções caem no padrão. */
    public int tamanhoEscolhido() {
        int t = inteiro(tamanho, Pagina.TAMANHO_PADRAO);
        return Pagina.TAMANHOS.contains(t) ? t : Pagina.TAMANHO_PADRAO;
    }

    // ────────────────────────────────────────────────────────────────────
    // Reconstrução da URL (exportação mantém os mesmos filtros)
    // ────────────────────────────────────────────────────────────────────

    /** Os filtros preenchidos, como "?chave=valor&...", ou vazio. */
    public String query() {
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put("q", q);
        valores.put("barema", barema);
        valores.put("turma", turma);
        valores.put("situacao", situacao);
        valores.put("integralizacao", integralizacao);
        valores.put("cadastro", cadastro);
        valores.put("usuario", usuario);
        valores.put("papel", papel);
        valores.put("de", de);
        valores.put("ate", ate);
        valores.put("referencia", referencia);
        valores.put("perfil", perfil);
        valores.put("ordem", ordem);
        valores.put("categoria", categoria);
        valores.put("uso", uso);
        valores.put("ordemTipos", ordemTipos);
        valores.put("tamanho", tamanho);

        String query = valores.entrySet().stream()
                .filter(e -> !vazio(e.getValue()))
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue().trim(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return query.isEmpty() ? "" : "?" + query;
    }

    /** A mesma URL, apontando para outra página. */
    public String queryPagina(int numero) {
        String base = query();
        return base + (base.isEmpty() ? "?" : "&") + "pagina=" + numero;
    }

    /** A mesma URL com outra quantidade de linhas por página (volta à primeira). */
    public String queryTamanho(int novoTamanho) {
        String anterior = tamanho;
        tamanho = String.valueOf(novoTamanho);
        try {
            return query();
        } finally {
            tamanho = anterior;
        }
    }

    /**
     * Verdadeiro quando algum filtro foi aplicado. Papel e referência não
     * contam sozinhos: só qualificam o usuário e o período.
     */
    public boolean algumFiltro() {
        for (String valor : new String[]{q, barema, turma, situacao, integralizacao,
                cadastro, usuario, de, ate, perfil, ordem, categoria, uso, ordemTipos}) {
            if (!vazio(valor)) return true;
        }
        return false;
    }

    // ────────────────────────────────────────────────────────────────────

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static int inteiro(String valor, int padrao) {
        if (vazio(valor)) return padrao;
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException ex) {
            return padrao;
        }
    }

    private static UUID uuid(String valor) {
        if (vazio(valor)) return null;
        try {
            return UUID.fromString(valor.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static LocalDate data(String valor) {
        if (vazio(valor)) return null;
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static boolean statusValido(String nome) {
        for (StatusSubmissao s : StatusSubmissao.values()) {
            if (s.name().equals(nome)) return true;
        }
        return false;
    }
}
