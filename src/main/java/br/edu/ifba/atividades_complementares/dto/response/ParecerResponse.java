package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Parecer consolidado das atividades complementares.
 *
 * Reúne apenas as atividades APROVADAS, agrupadas por categoria e
 * respeitando o teto de cada uma.
 *
 * O documento não traz assinaturas: a autenticidade é conferida pelo código
 * de verificação impresso no rodapé, que só existe no parecer definitivo.
 * Enquanto a avaliação não é encerrada, o parecer sai marcado como parcial e
 * sem código.
 */
public record ParecerResponse(
        String discenteNome,
        String discenteMatricula,
        String discenteEmail,
        String baremaNome,
        int horasExigidas,
        int minimoCategorias,
        int horasAproveitadas,
        int categoriasPontuadas,
        int totalAtividades,
        boolean requisitosAtendidos,
        boolean definitivo,
        String codigoVerificacao,
        List<String> pendencias,
        List<Categoria> categorias,
        LocalDateTime concluidoEm,
        LocalDateTime emitidoEm
) {

    /** Uma categoria do barema com as atividades aprovadas nela. */
    public record Categoria(
            String nome,
            int horasComputadas,
            int horasAproveitadas,
            int horasMaximas,
            List<Atividade> atividades
    ) {
        public boolean isTemExcedente() {
            return horasComputadas > horasAproveitadas;
        }

        public int getExcedente() {
            return Math.max(0, horasComputadas - horasAproveitadas);
        }

        public boolean isVazia() {
            return atividades.isEmpty();
        }
    }

    /** Uma atividade aprovada, como aparece no parecer. */
    public record Atividade(
            String tipoDescricao,
            String descricao,
            LocalDate dataInicio,
            LocalDate dataFim,
            int quantidadeUtilizacoes,
            int valorComputado,
            boolean corrigido
    ) {
        public boolean isPeriodo() {
            return dataFim != null;
        }

        public boolean isMultiplo() {
            return quantidadeUtilizacoes > 1;
        }
    }

    public int getHorasRestantes() {
        return Math.max(0, horasExigidas - horasAproveitadas);
    }

    public int getCategoriasRestantes() {
        return Math.max(0, minimoCategorias - categoriasPontuadas);
    }

    public boolean isParcial() {
        return !definitivo;
    }

    /** Só o parecer definitivo recebe código. */
    public boolean isTemCodigo() {
        return codigoVerificacao != null && !codigoVerificacao.isBlank();
    }
}
