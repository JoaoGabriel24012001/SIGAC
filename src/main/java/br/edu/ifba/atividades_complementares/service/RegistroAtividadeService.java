package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.request.RegistroAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.ProgressoBarema;
import br.edu.ifba.atividades_complementares.dto.response.RegistroAtividadeResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoResponse;
import br.edu.ifba.atividades_complementares.dto.response.TipoDisponivelResponse;

public interface RegistroAtividadeService {

    /** Tipos que o discente pode registrar, com o saldo de utilizações. */
    List<TipoDisponivelResponse> listarTiposDisponiveis(UUID discenteId);

    /** Registros já feitos pelo discente. */
    List<RegistroAtividadeResponse> listarDoDiscente(UUID discenteId);

    RegistroAtividadeResponse buscar(UUID registroId, UUID discenteId);

    /** Cria o registro e grava os comprovantes anexados. */
    RegistroAtividadeResponse registrar(UUID discenteId,
                                        RegistroAtividadeRequest request,
                                        List<MultipartFile> comprovantes);

    /** Atualiza descrição/data e, opcionalmente, adiciona novos comprovantes. */
    RegistroAtividadeResponse atualizar(UUID registroId,
                                        UUID discenteId,
                                        RegistroAtividadeRequest request,
                                        List<MultipartFile> novosComprovantes);

    void excluir(UUID registroId, UUID discenteId);

    void excluirComprovante(UUID comprovanteId, UUID discenteId);

    /** Progresso do discente em relação ao barema, com detalhe por categoria. */
    ProgressoBarema obterProgresso(UUID discenteId);

    // ── Submissão ───────────────────────────────────────────────────────────

    /** Submissão em aberto do discente, se houver. */
    Optional<SubmissaoResponse> submissaoEmAberto(UUID discenteId);

    /** Histórico de submissões do discente. */
    List<SubmissaoResponse> historicoSubmissoes(UUID discenteId);

    /**
     * Envia o conjunto de atividades para análise da coordenação.
     * Exige que os requisitos do barema estejam cumpridos e que não haja
     * outra submissão em aberto.
     */
    SubmissaoResponse enviarSubmissao(UUID discenteId);
}
