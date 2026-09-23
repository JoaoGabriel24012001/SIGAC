package br.edu.ifba.atividades_complementares.service;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.response.TriagemResponse;
import br.edu.ifba.atividades_complementares.model.enums.AcaoComprovante;

/**
 * Triagem dos comprovantes antes da análise de mérito.
 *
 * Pré-análise: um avaliador aprova cada comprovante ou o encaminha para
 * conferência. Conferência: um conferente aprova ou rejeita os encaminhados.
 */
public interface ConferenciaService {

    /** Submissão em triagem, com os comprovantes da etapa corrente. */
    TriagemResponse detalhar(UUID submissaoId);

    /** Aprova, encaminha para conferência ou rejeita um comprovante. */
    void decidirComprovante(UUID submissaoId, UUID comprovanteId,
                            AcaoComprovante acao, String observacao, UUID usuarioId);

    /**
     * Encerra a pré-análise. Exige que nenhum comprovante esteja pendente.
     * Havendo encaminhamentos, a submissão vai para conferência; caso
     * contrário, segue direto para análise.
     */
    void concluirPreAnalise(UUID submissaoId, UUID avaliadorId);

    /**
     * Encerra a conferência. Exige que nenhum comprovante continue
     * aguardando decisão. Se as atividades que restaram com comprovação
     * ainda cumprem o barema, a submissão segue para análise; senão, volta
     * ao discente.
     */
    void concluirConferencia(UUID submissaoId, UUID conferenteId);

    /** Remove um comprovante durante a triagem ou a análise. */
    void removerComprovante(UUID submissaoId, UUID comprovanteId, UUID usuarioId);
}
