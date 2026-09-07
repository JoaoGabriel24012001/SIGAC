package br.edu.ifba.atividades_complementares.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "barema_tipo_atividade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaremaTipoAtividade {

    @EmbeddedId
    private BaremaTipoAtividadeId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("baremaId")
    @JoinColumn(name = "barema_id")
    private Barema barema;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("tipoAtividadeId")
    @JoinColumn(name = "tipo_atividade_id")
    private TipoAtividade tipoAtividade;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidade_id", nullable = false)
    private UnidadeTipoAtividade unidade;

    @Column(name = "valor_por_registro", nullable = false)
    private Integer valorPorRegistro;

    @Column(name = "maximo_total", nullable = false)
    private Integer maximoTotal;

    @Column(name = "max_utilizacoes", nullable = false)
    private Integer maxUtilizacoes;

    /** Posição deste tipo na exibição do barema (1 = primeiro). */
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao;
}
