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
@Table(name = "barema_subcategoria")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaremaSubcategoria {

    @EmbeddedId
    private BaremaSubcategoriaId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("baremaId")
    @JoinColumn(name = "barema_id")
    private Barema barema;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("subcategoriaId")
    @JoinColumn(name = "subcategoria_id")
    private Subcategoria subcategoria;

    @Column(name = "horas_maximas", nullable = false)
    private Integer horasMaximas;
}
