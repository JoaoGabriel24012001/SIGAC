package br.edu.ifba.atividades_complementares.service;

import br.edu.ifba.atividades_complementares.dto.request.UnidadeTipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.UnidadeTipoAtividadeResponse;

import java.util.List;
import java.util.UUID;

public interface UnidadeTipoAtividadeService {

    UnidadeTipoAtividadeResponse criar(UnidadeTipoAtividadeRequest request);

    UnidadeTipoAtividadeResponse atualizar(UUID id, UnidadeTipoAtividadeRequest request);

    UnidadeTipoAtividadeResponse buscarPorId(UUID id);

    List<UnidadeTipoAtividadeResponse> listarTodas();

    long contar();

    void excluir(UUID id);
}
