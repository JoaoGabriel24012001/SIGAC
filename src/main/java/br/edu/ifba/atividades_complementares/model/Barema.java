package br.edu.ifba.atividades_complementares.model;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "barema")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Barema extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(name = "ano_ppc", nullable = false)
    private Short anoPpc;

    @Column(name = "horas_totais_exigidas", nullable = false)
    private Integer horasTotaisExigidas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id")
    private Funcionario funcionario;
}
