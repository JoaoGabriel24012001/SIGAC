package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Situação de cada discente diante do barema.
 *
 * Duas medidas convivem aqui, ambas respeitando o teto de cada categoria:
 * horas APROVADAS (o que já vale para o parecer) e horas REGISTRADAS (tudo
 * que não foi rejeitado, inclusive o que ainda está em análise).
 */
public record RelatorioDiscentes(
        List<Linha> linhas,
        Resumo resumo
) {

    public record Linha(
            UUID id,
            String nome,
            String email,
            String matricula,
            String turma,
            UUID baremaId,
            String baremaNome,
            boolean cadastroCompleto,
            int atividades,
            int aprovadas,
            int emAnalise,
            int rejeitadas,
            int horasRegistradas,
            int horasAprovadas,
            int horasExigidas,
            int categoriasAprovadas,
            int minimoCategorias,
            boolean baremaCumprido,
            UUID submissaoId,
            String situacao,
            String situacaoDescricao,
            LocalDateTime enviadaEm,
            String codigoParecer
    ) {
        public String getTurmaRotulo() {
            return FiltroRelatorio.rotuloTurma(turma);
        }

        public boolean isTemBarema() {
            return baremaId != null;
        }

        public boolean isTemSubmissao() {
            return submissaoId != null;
        }

        public boolean isTemParecer() {
            return codigoParecer != null && !codigoParecer.isBlank();
        }

        /** Progresso das horas aprovadas, de 0 a 100. */
        public int getPercentualAprovado() {
            return Percentual.limitado(horasAprovadas, horasExigidas);
        }

        /** Progresso das horas registradas (inclui o que está em análise). */
        public int getPercentualRegistrado() {
            return Percentual.limitado(horasRegistradas, horasExigidas);
        }

        /** Horas registradas que ainda dependem de análise. */
        public int getHorasEmAnalise() {
            return Math.max(0, horasRegistradas - horasAprovadas);
        }

        public String getSituacaoBarema() {
            if (!isTemBarema()) return "Sem barema";
            if (baremaCumprido) return "Cumprido";
            if (atividades == 0) return "Sem atividades";
            return "Em andamento";
        }
    }

    public record Resumo(
            int total,
            int comBarema,
            int comSubmissao,
            int baremaCumprido,
            int semAtividades,
            int mediaHorasAprovadas
    ) {
        public int getSemSubmissao() {
            return total - comSubmissao;
        }

        public int getPercentualCumprido() {
            return Percentual.de(baremaCumprido, comBarema);
        }
    }
}
