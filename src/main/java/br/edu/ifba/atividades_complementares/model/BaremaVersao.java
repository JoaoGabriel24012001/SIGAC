package br.edu.ifba.atividades_complementares.model;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma versão registrada das regras de um barema (RF12).
 *
 * Quando um barema que já tem atividades validadas é alterado, as regras em
 * vigor ficam guardadas aqui antes e depois da alteração. Cada versão é uma
 * cópia completa — dados gerais, categorias com seus tetos e tipos de
 * atividade com seus valores —, para que se saiba quais regras valiam em
 * cada momento mesmo depois de novas alterações ou de mudanças nos nomes do
 * catálogo.
 */
@Entity
@Table(
    name = "barema_versao",
    uniqueConstraints = @UniqueConstraint(
            name = "uq_barema_versao_numero", columnNames = {"barema_id", "numero"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaremaVersao extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barema_id", nullable = false)
    private Barema barema;

    /** Sequencial dentro do barema, a partir de 1. */
    @Column(nullable = false)
    private Integer numero;

    /** O que motivou a versão, como "Dados gerais alterados". */
    @Column(nullable = false, length = 200)
    private String descricao;

    /** Cópia das regras em JSON ({@code BaremaSnapshot}). */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String snapshot;

    /** Quem fez a alteração; nulo na versão inicial, registrada automaticamente. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrado_por_id")
    private Usuario registradoPor;
}
