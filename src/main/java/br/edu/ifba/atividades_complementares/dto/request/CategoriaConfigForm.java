package br.edu.ifba.atividades_complementares.dto.request;

import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma categoria vinculada ao barema, com suas horas máximas.
 * Classe (não record) para permitir binding de lista via @ModelAttribute.
 */
@Getter
@Setter
@NoArgsConstructor
public class CategoriaConfigForm {

    private UUID categoriaId;
    private Integer horasMaximas;
}
