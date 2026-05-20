package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.response.BaremaResponse;

public interface BaremaService {

    BaremaResponse criar(BaremaRequest request, UUID usuarioLogadoId);

    BaremaResponse atualizar(UUID id, BaremaRequest request);

    BaremaResponse buscarPorId(UUID id);

    List<BaremaResponse> listarTodos();

    void excluir(UUID id);
}
