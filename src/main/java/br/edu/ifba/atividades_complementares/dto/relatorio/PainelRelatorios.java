package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;
import java.util.UUID;

/** Visão geral: números do curso e o agregado por barema. */
public record PainelRelatorios(
        int discentes,
        int cadastrosCompletos,
        int comBarema,
        int baremaCumprido,
        int semAtividades,
        List<Etapa> etapas,
        int assinaturasPendentes,
        int submissoesParadas,
        int diasParada,
        List<LinhaBarema> baremas
) {

    public int getPercentualCumprido() {
        return Percentual.de(baremaCumprido, comBarema);
    }

    public int getEmAberto() {
        return etapas.stream().filter(Etapa::emAberto).mapToInt(Etapa::quantidade).sum();
    }

    public int getTotalSubmissoes() {
        return etapas.stream().mapToInt(Etapa::quantidade).sum();
    }

    public int getSemBarema() {
        return discentes - comBarema;
    }

    /** Quantas submissões estão em cada situação. */
    public record Etapa(
            String status,
            String descricao,
            int quantidade,
            boolean emAberto
    ) {
    }

    /** Relatório agregado de um barema. */
    public record LinhaBarema(
            UUID id,
            String nome,
            int horasExigidas,
            int minimoCategorias,
            int discentes,
            int semSubmissao,
            int emAberto,
            int devolvidas,
            int concluidas,
            int baremaCumprido,
            int mediaHorasAprovadas
    ) {
        public int getPercentualCumprido() {
            return Percentual.de(baremaCumprido, discentes);
        }
    }
}
