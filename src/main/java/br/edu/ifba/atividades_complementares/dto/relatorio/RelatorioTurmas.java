package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;

/** Integralização agrupada pela turma de ingresso. */
public record RelatorioTurmas(
        List<Linha> linhas,
        Linha total
) {

    public record Linha(
            String turma,
            int discentes,
            int comBarema,
            int semAtividades,
            int comSubmissao,
            int emAberto,
            int devolvidas,
            int concluidas,
            int baremaCumprido,
            long somaHorasAprovadas,
            long somaHorasRegistradas
    ) {
        public String getTurmaRotulo() {
            return turma == null ? "Total" : FiltroRelatorio.rotuloTurma(turma);
        }

        public int getPercentualCumprido() {
            return Percentual.de(baremaCumprido, comBarema);
        }

        public int getMediaHorasAprovadas() {
            return Percentual.media(somaHorasAprovadas, comBarema);
        }

        public int getMediaHorasRegistradas() {
            return Percentual.media(somaHorasRegistradas, comBarema);
        }
    }
}
