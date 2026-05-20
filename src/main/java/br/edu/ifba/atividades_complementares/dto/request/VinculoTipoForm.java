package br.edu.ifba.atividades_complementares.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class VinculoTipoForm {

    private UUID tipoAtividadeId;

    private boolean selecionado;

    private UUID unidadeId;

    private Integer valorPorRegistro;

    private Integer maximoTotal;

    private Integer maxUtilizacoes;
}
