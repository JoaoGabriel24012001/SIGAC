package br.edu.ifba.atividades_complementares.model;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BaremaCategoriaId implements Serializable {

    @Column(name = "barema_id")
    private UUID baremaId;

    @Column(name = "categoria_id")
    private UUID categoriaId;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BaremaCategoriaId that)) return false;
        return Objects.equals(baremaId, that.baremaId)
            && Objects.equals(categoriaId, that.categoriaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(baremaId, categoriaId);
    }
}
