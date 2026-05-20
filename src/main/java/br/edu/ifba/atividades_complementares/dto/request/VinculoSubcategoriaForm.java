package br.edu.ifba.atividades_complementares.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class VinculoSubcategoriaForm {

    private UUID subcategoriaId;

    private boolean selecionada;

    private Integer horasMaximas;
}
