package br.edu.ifba.atividades_complementares.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class VinculoCategoriaForm {

    private UUID categoriaId;

    /** true se o checkbox foi marcado */
    private boolean selecionada;

    private Integer horasMaximas;
}
