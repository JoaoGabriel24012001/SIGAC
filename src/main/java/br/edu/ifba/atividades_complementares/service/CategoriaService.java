package br.edu.ifba.atividades_complementares.service;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.CategoriaResponse;

import java.util.List;
import java.util.UUID;

public interface CategoriaService {

    CategoriaResponse criar(CategoriaRequest request);

    CategoriaResponse atualizar(UUID id, CategoriaRequest request);

    CategoriaResponse buscarPorId(UUID id);

    List<CategoriaResponse> listarTodas();

    long contar();

    void excluir(UUID id);
}
