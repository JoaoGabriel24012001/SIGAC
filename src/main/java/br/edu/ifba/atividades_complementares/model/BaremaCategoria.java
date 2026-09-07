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
@Table(name = "barema_categoria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaremaCategoria {

    @EmbeddedId
    private BaremaCategoriaId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("baremaId")
    @JoinColumn(name = "barema_id")
    private Barema barema;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("categoriaId")
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(name = "horas_maximas", nullable = false)
    private Integer horasMaximas;

    /** Posição desta categoria na exibição do barema (1 = primeira). */
    @Column(name = "ordem_exibicao", nullable = false)
    private Integer ordemExibicao;
}
