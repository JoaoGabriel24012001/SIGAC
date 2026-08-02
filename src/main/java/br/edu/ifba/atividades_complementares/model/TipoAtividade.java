package br.edu.ifba.atividades_complementares.model;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import jakarta.persistence.Column;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tipo_atividade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TipoAtividade extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategoria_id")
    private Subcategoria subcategoria;

    @Column(nullable = false, length = 255)
    private String descricao;

    public UUID getSubcategoriaId() {
        return subcategoria != null ? subcategoria.getId() : null;
    }

    public String getBreadcrumb() {
        if (subcategoria != null) {
            return subcategoria.getCategoria().getNome() + " > " + subcategoria.getNome();
        }
        if (categoria != null) {
            return categoria.getNome();
        }
        return "";
    }

    /**
     * Garante que o tipo está vinculado a uma categoria OU subcategoria,
     * nunca às duas e nunca a nenhuma.
     * Esta validação é redundante com a CHECK constraint no banco,
     * mas serve como defesa em profundidade.
     */
    @PrePersist
    @PreUpdate
    private void validarVinculo() {
        boolean temCategoria = (categoria != null);
        boolean temSubcategoria = (subcategoria != null);

        if (temCategoria == temSubcategoria) {
            throw new IllegalStateException(
                "TipoAtividade deve estar vinculado a uma categoria OU subcategoria, nunca aos dois ou a nenhum."
            );
        }
    }
}
