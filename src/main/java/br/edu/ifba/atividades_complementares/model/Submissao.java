package br.edu.ifba.atividades_complementares.model;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Envio do conjunto de atividades do discente para análise da coordenação.
 *
 * Os totais são gravados no momento do envio, preservando o que foi
 * efetivamente submetido mesmo que o discente registre novas atividades
 * depois.
 */
@Entity
@Table(name = "submissao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Submissao extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discente_id", nullable = false)
    private Discente discente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSubmissao status;

    @Column(name = "horas_no_envio", nullable = false)
    private Integer horasNoEnvio;

    @Column(name = "categorias_no_envio", nullable = false)
    private Integer categoriasNoEnvio;

    @Column(name = "total_atividades", nullable = false)
    private Integer totalAtividades;

    @Column(length = 500)
    private String observacao;
}
