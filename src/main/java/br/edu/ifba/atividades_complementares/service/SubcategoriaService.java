package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.SubcategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.SubcategoriaResponse;

public interface SubcategoriaService {

    SubcategoriaResponse criar(SubcategoriaRequest request);

    SubcategoriaResponse atualizar(UUID id, SubcategoriaRequest request);

    SubcategoriaResponse buscarPorId(UUID id);

    List<SubcategoriaResponse> listarTodas();

    List<SubcategoriaResponse> listarPorCategoria(UUID categoriaId);

    void excluir(UUID id);
}
