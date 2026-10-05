package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;

/**
 * Um registro visto pelo avaliador na análise de mérito.
 *
 * Os comprovantes REJEITADOS na conferência não são listados: já foram
 * descartados como prova, e exibi-los levaria o avaliador a considerar um
 * documento que a etapa anterior recusou.
 */
public record RegistroAnaliseResponse(
        UUID id,
        UUID tipoAtividadeId,
        String tipoDescricao,
        String breadcrumb,
        UUID categoriaId,
        String categoriaNome,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        Integer quantidadeUtilizacoes,
        Integer valorUnitario,
        Integer valorComputado,
        String status,
        String statusDescricao,
        String observacaoAvaliador,
        boolean analisado,
        String avaliadoPorNome,
        LocalDateTime avaliadoEm,
        boolean corrigido,
        String tipoOriginalDescricao,
        Integer quantidadeOriginal,
        String corrigidoPorNome,
        LocalDateTime corrigidoEm,
        int comprovantesRejeitados,
        List<ComprovanteResponse> comprovantes
) {
    public static RegistroAnaliseResponse de(RegistroAtividade r) {
        TipoAtividade t = r.getTipoAtividade();
        boolean viaSub = t.getSubcategoria() != null;
        TipoAtividade original = r.getTipoAtividadeOriginal();

        // Só entram os comprovantes que sobreviveram à triagem
        List<ComprovanteResponse> validos = r.getComprovantes().stream()
                .filter(c -> c.getStatus() != StatusComprovante.REJEITADO)
                .map(ComprovanteResponse::de)
                .toList();

        int rejeitados = (int) r.getComprovantes().stream()
                .filter(c -> c.getStatus() == StatusComprovante.REJEITADO)
                .count();

        return new RegistroAnaliseResponse(
                r.getId(),
                t.getId(),
                t.getDescricao(),
                t.getBreadcrumb(),
                viaSub ? t.getSubcategoria().getCategoria().getId()
                       : (t.getCategoria() != null ? t.getCategoria().getId() : null),
                viaSub ? t.getSubcategoria().getCategoria().getNome()
                       : (t.getCategoria() != null ? t.getCategoria().getNome() : null),
                r.getDescricao(),
                r.getDataInicio(),
                r.getDataFim(),
                r.getQuantidadeUtilizacoes(),
                r.getValorUnitario(),
                r.getValorComputado(),
                r.getStatus().name(),
                r.getStatus().getDescricao(),
                r.getObservacaoAvaliador(),
                r.getStatus().isAnalisado(),
                r.getAvaliadoPor() != null ? r.getAvaliadoPor().getNome() : null,
                r.getAvaliadoEm(),
                r.isCorrigido(),
                original != null ? original.getDescricao() : null,
                r.getQuantidadeOriginal(),
                r.getCorrigidoPor() != null ? r.getCorrigidoPor().getNome() : null,
                r.getCorrigidoEm(),
                rejeitados,
                validos
        );
    }

    public boolean isPeriodo() {
        return dataFim != null;
    }

    public boolean isMultiplo() {
        return quantidadeUtilizacoes != null && quantidadeUtilizacoes > 1;
    }

    /** Verdadeiro quando a correção mudou o tipo, e não apenas a quantidade. */
    public boolean isTipoAlterado() {
        return corrigido && tipoOriginalDescricao != null
                && !tipoOriginalDescricao.equals(tipoDescricao);
    }

    /** Há autoria registrada a exibir. */
    public boolean isTemAutoria() {
        return avaliadoPorNome != null;
    }

    /**
     * A atividade perdeu comprovantes na conferência. Vale sinalizar: o
     * avaliador precisa saber que o conjunto de provas está reduzido.
     */
    public boolean isTeveComprovanteRejeitado() {
        return comprovantesRejeitados > 0;
    }

    /** Nenhum comprovante sobrou — a atividade está sem prova. */
    public boolean isSemComprovacao() {
        return comprovantes.isEmpty();
    }

    /**
     * O que foi feito por último. A correção prevalece quando é mais recente
     * que a mudança de situação.
     */
    public String getAcaoDescricao() {
        boolean correcaoMaisRecente = corrigido && corrigidoEm != null
                && (avaliadoEm == null || !corrigidoEm.isBefore(avaliadoEm));
        if (correcaoMaisRecente) return "Corrigida";
        return switch (status) {
            case "APROVADA" -> "Aprovada";
            case "REJEITADA" -> "Rejeitada";
            case "DEVOLVIDA" -> "Devolvida";
            default -> "Analisada";
        };
    }
}
