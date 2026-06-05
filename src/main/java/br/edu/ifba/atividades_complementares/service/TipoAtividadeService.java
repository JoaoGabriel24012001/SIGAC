package br.edu.ifba.atividades_complementares.service;

import br.edu.ifba.atividades_complementares.dto.request.TipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.TipoAtividadeResponse;

import java.util.List;
import java.util.UUID;

public interface TipoAtividadeService {

    TipoAtividadeResponse criar(TipoAtividadeRequest request);

    TipoAtividadeResponse atualizar(UUID id, TipoAtividadeRequest request);

    TipoAtividadeResponse buscarPorId(UUID id);

    List<TipoAtividadeResponse> listarTodos();

    long contar();

    void excluir(UUID id);
}
