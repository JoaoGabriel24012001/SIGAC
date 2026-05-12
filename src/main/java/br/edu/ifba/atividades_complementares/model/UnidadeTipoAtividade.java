package br.edu.ifba.atividades_complementares.model;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "unidade_tipo_atividade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UnidadeTipoAtividade extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String descricao;
}
