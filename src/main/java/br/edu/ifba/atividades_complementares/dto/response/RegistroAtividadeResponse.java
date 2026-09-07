package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;

/**
 * Registro pronto para exibição. Montado dentro da transação, porque o
 * projeto roda com open-in-view: false.
 */
public record RegistroAtividadeResponse(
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
        boolean editavel,
        List<ComprovanteResponse> comprovantes
) {
    public static RegistroAtividadeResponse de(RegistroAtividade r) {
        TipoAtividade t = r.getTipoAtividade();
        boolean viaSub = t.getSubcategoria() != null;
        return new RegistroAtividadeResponse(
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
                r.isEditavel(),
                r.getComprovantes().stream().map(ComprovanteResponse::de).toList()
        );
    }

    /** Verdadeiro quando o registro representa mais de uma utilização. */
    public boolean isMultiplo() {
        return quantidadeUtilizacoes != null && quantidadeUtilizacoes > 1;
    }

    /** Verdadeiro quando a atividade se estendeu por um intervalo de dias. */
    public boolean isPeriodo() {
        return dataFim != null;
    }
}
