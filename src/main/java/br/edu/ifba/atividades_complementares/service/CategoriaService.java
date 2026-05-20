package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.CategoriaResponse;

public interface CategoriaService {

    CategoriaResponse criar(CategoriaRequest request);

    CategoriaResponse atualizar(UUID id, CategoriaRequest request);

    CategoriaResponse buscarPorId(UUID id);

    List<CategoriaResponse> listarTodas();

    void excluir(UUID id);
}
