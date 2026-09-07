package br.edu.ifba.atividades_complementares.service;

import java.util.UUID;

public interface NotificacaoService {

    /**
     * Avisa a equipe institucional de que um discente enviou sua submissão.
     * A mensagem entra na fila; o envio ocorre em segundo plano.
     */
    void notificarSubmissaoEnviada(UUID discenteId);

    /** Avisa o discente de que sua submissão foi analisada. */
    void notificarValidacaoConcluida(UUID discenteId, String resumo);

    /** Avisa o discente de que uma atividade voltou para correção. */
    void notificarAtividadeDevolvida(UUID discenteId, String atividade, String motivo);

    /** Processa a fila: envia as pendentes e registra o resultado. */
    int processarFila();
}
