package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.AnaliseAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.request.CorrecaoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoDetalheResponse;
import br.edu.ifba.atividades_complementares.dto.response.TipoDisponivelResponse;

public interface AvaliacaoService {

    /** Submissão com atividades e participantes da análise. */
    SubmissaoDetalheResponse detalhar(UUID submissaoId, UUID avaliadorId);

    /** Aprova, rejeita ou devolve uma atividade. */
    void analisar(UUID submissaoId, AnaliseAtividadeRequest request, UUID avaliadorId);

    /** Corrige o tipo e a quantidade de utilizações de uma atividade. */
    void corrigir(UUID submissaoId, CorrecaoAtividadeRequest request, UUID avaliadorId);

    /**
     * Registra que o avaliador concluiu sua parte.
     * Não encerra a submissão — isso cabe a concluirAvaliacaoFinal.
     */
    void concluirMinhaAnalise(UUID submissaoId, UUID avaliadorId);

    /** Desfaz a própria assinatura, para retomar a discussão. */
    void reabrirMinhaAnalise(UUID submissaoId, UUID avaliadorId);

    /**
     * Dispensa um avaliador desta análise.
     *
     * Só o próprio avaliador pode se dispensar, ou o coordenador pode
     * dispensar qualquer um. Um avaliador não afasta outro da comissão.
     */
    void dispensarAvaliador(UUID submissaoId, UUID avaliadorId,
                            String motivo, UUID solicitanteId);

    /**
     * Encerra a avaliação e emite o parecer.
     * Exige que todos tenham assinado e que nada esteja pendente.
     */
    void concluirAvaliacaoFinal(UUID submissaoId, UUID avaliadorId);

    /** Parecer consolidado com as atividades aprovadas. */
    ParecerResponse gerarParecer(UUID submissaoId);

    /** Tipos do barema do discente, para o seletor da correção. */
    List<TipoDisponivelResponse> tiposDoBaremaDoDiscente(UUID submissaoId);
}
