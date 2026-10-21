package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Relatório individual: o discente diante do barema, categoria por
 * categoria, com todas as atividades e o histórico da submissão.
 */
public record DetalheDiscente(
        UUID id,
        String nome,
        String email,
        String matricula,
        String telefone,
        String turma,
        LocalDate dataMatricula,
        boolean cadastroCompleto,
        String baremaNome,
        int horasExigidas,
        int minimoCategorias,
        int horasAprovadas,
        int horasRegistradas,
        int categoriasAprovadas,
        int categoriasRegistradas,
        boolean baremaCumprido,
        List<String> pendencias,
        int aprovadas,
        int pendentes,
        int devolvidas,
        int rejeitadas,
        List<Categoria> categorias,
        List<Atividade> atividades,
        List<Submissao> submissoes
) {

    public String getTurmaRotulo() {
        return FiltroRelatorio.rotuloTurma(turma);
    }

    public boolean isTemBarema() {
        return baremaNome != null;
    }

    public int getTotalAtividades() {
        return atividades.size();
    }

    public int getPercentualAprovado() {
        return Percentual.limitado(horasAprovadas, horasExigidas);
    }

    public int getPercentualRegistrado() {
        return Percentual.limitado(horasRegistradas, horasExigidas);
    }

    /** Uma categoria do barema e o que o discente tem nela. */
    public record Categoria(
            String nome,
            int teto,
            int horasAprovadasBrutas,
            int horasAprovadas,
            int horasRegistradas,
            int atividades,
            int aprovadas,
            int emAnalise,
            int rejeitadas
    ) {
        public int getPercentualAprovado() {
            return Percentual.limitado(horasAprovadas, teto);
        }

        public int getPercentualRegistrado() {
            return Percentual.limitado(horasRegistradas, teto);
        }

        /** Horas aprovadas que passaram do teto e não contam. */
        public int getExcedente() {
            return Math.max(0, horasAprovadasBrutas - horasAprovadas);
        }

        public boolean isPontuada() {
            return horasAprovadas > 0;
        }
    }

    /** Uma atividade registrada, com a última decisão sobre ela. */
    public record Atividade(
            LocalDate dataInicio,
            LocalDate dataFim,
            String categoria,
            String tipo,
            String descricao,
            int utilizacoes,
            int horas,
            String status,
            String statusDescricao,
            String decididoPor,
            LocalDateTime decididoEm,
            String observacao,
            String corrigidoPor,
            int comprovantes,
            int comprovantesRejeitados
    ) {
        public boolean isPeriodo() {
            return dataFim != null;
        }

        public boolean isCorrigida() {
            return corrigidoPor != null;
        }
    }

    /** Uma submissão do discente e quem atuou em cada etapa. */
    public record Submissao(
            UUID id,
            String status,
            String statusDescricao,
            LocalDateTime enviadaEm,
            int horasNoEnvio,
            int totalAtividades,
            String preAnalisePor,
            LocalDateTime preAnaliseEm,
            String conferenciaPor,
            LocalDateTime conferenciaEm,
            List<MembroComissao> comissao,
            String encerradaPor,
            LocalDateTime encerradaEm,
            String codigoParecer,
            LocalDateTime parecerEmitidoEm
    ) {
        public boolean isTemParecer() {
            return parecerEmitidoEm != null;
        }

        public boolean isTemCodigo() {
            return codigoParecer != null && !codigoParecer.isBlank();
        }
    }
}
