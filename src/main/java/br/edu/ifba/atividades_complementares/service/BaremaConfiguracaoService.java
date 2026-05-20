package br.edu.ifba.atividades_complementares.service;

import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosCategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosSubcategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosTiposRequest;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaSubcategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;

import java.util.List;
import java.util.UUID;

public interface BaremaConfiguracaoService {

    void salvarVinculosCategorias(UUID baremaId, SalvarVinculosCategoriasRequest request);

    void salvarVinculosSubcategorias(UUID baremaId, SalvarVinculosSubcategoriasRequest request);

    void salvarVinculosTipos(UUID baremaId, SalvarVinculosTiposRequest request);

    List<BaremaCategoria> listarVinculosCategorias(UUID baremaId);

    List<BaremaSubcategoria> listarVinculosSubcategorias(UUID baremaId);

    List<BaremaTipoAtividade> listarVinculosTipos(UUID baremaId);
}
