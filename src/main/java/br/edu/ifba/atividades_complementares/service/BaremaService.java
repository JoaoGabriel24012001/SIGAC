package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.request.FiltroBarema;
import br.edu.ifba.atividades_complementares.dto.response.BaremaListaResponse;
import br.edu.ifba.atividades_complementares.dto.response.BaremaResponse;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;

public interface BaremaService {

    BaremaResponse criar(BaremaRequest request, UUID usuarioLogadoId);

    /**
     * Altera os dados gerais do barema (RF12).
     *
     * Se o barema está atribuído a discentes, a alteração só é aplicada com
     * {@code alteracaoConfirmada}; se já tem atividades validadas, ela é
     * registrada no histórico de versões.
     */
    BaremaResponse atualizar(UUID id, BaremaRequest request, UUID usuarioLogadoId, boolean alteracaoConfirmada);

    BaremaResponse buscarPorId(UUID id);

    List<BaremaResponse> listarTodos();

    /** Consulta com filtros por versão do PPC, situação e identificação (RF14). */
    List<BaremaListaResponse> listar(FiltroBarema filtro);

    /** Anos de PPC com barema cadastrado, do mais recente ao mais antigo. */
    List<Short> anosPpc();

    /** Discentes e atividades vinculados ao barema, e a versão atual. */
    UsoBarema uso(UUID id);

    /**
     * Exclui o barema, desde que não tenha discentes nem atividades
     * vinculados; do contrário lança {@code BaremaVinculadoException} (RF13).
     */
    void excluir(UUID id);

    /** Inativa o barema e devolve o nome dele, para a mensagem (RF13). */
    String inativar(UUID id);

    /** Reativa o barema e devolve o nome dele, para a mensagem. */
    String reativar(UUID id);
}
