package br.edu.ifba.atividades_complementares.dto.request;

import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Um tipo de atividade vinculado ao barema, com sua unidade e regras.
 * O máximo total é calculado no servidor (valorPorRegistro × maxUtilizacoes).
 * Classe (não record) para permitir binding de lista via @ModelAttribute.
 */
@Getter
@Setter
@NoArgsConstructor
public class TipoConfigForm {

    private UUID tipoAtividadeId;
    private UUID unidadeId;
    private Integer valorPorRegistro;
    private Integer maxUtilizacoes;
}
