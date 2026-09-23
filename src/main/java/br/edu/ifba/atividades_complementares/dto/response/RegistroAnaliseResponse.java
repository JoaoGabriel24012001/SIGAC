package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;

/**
 * Um registro visto pelo avaliador, com o necessário para decidir:
 * descrição, período, valor, comprovantes, quem tomou a última decisão e,
 * quando houver, o que o discente havia cadastrado antes da correção.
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
        List<ComprovanteResponse> comprovantes
) {
    public static RegistroAnaliseResponse de(RegistroAtividade r) {
        TipoAtividade t = r.getTipoAtividade();
        boolean viaSub = t.getSubcategoria() != null;
        TipoAtividade original = r.getTipoAtividadeOriginal();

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
                r.getComprovantes().stream().map(ComprovanteResponse::de).toList()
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
