package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.UnidadeTipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.UnidadeTipoAtividadeResponse;

public interface UnidadeTipoAtividadeService {

    UnidadeTipoAtividadeResponse criar(UnidadeTipoAtividadeRequest request);

    UnidadeTipoAtividadeResponse atualizar(UUID id, UnidadeTipoAtividadeRequest request);

    UnidadeTipoAtividadeResponse buscarPorId(UUID id);

    List<UnidadeTipoAtividadeResponse> listarTodas();

    void excluir(UUID id);
}
