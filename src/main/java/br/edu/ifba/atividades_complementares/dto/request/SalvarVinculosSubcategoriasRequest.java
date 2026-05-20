package br.edu.ifba.atividades_complementares.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SalvarVinculosSubcategoriasRequest {

    private List<VinculoSubcategoriaForm> vinculos = new ArrayList<>();
}
