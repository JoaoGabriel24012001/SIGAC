package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.Notificacao;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusNotificacao;
import br.edu.ifba.atividades_complementares.model.enums.TipoNotificacao;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.NotificacaoDestinatarioRepository;
import br.edu.ifba.atividades_complementares.repository.NotificacaoRepository;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoServiceImpl implements NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final NotificacaoDestinatarioRepository destinatarioRepository;
    private final DiscenteRepository discenteRepository;
    private final MontadorEmail montadorEmail;
    private final EntregadorNotificacao entregador;

    /** Perfis que recebem aviso de nova submissão. */
    private static final List<PerfilUsuario> PERFIS_COORDENACAO =
            List.of(PerfilUsuario.COORDENADOR);

    @Value("${app.url-base:http://localhost:8080}")
    private String urlBase;

    @Value("${app.email.max-tentativas:5}")
    private int maxTentativas;

    @Value("${app.email.lote:20}")
    private int tamanhoLote;

    // ────────────────────────────────────────────────────────────────────
    // Eventos
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void notificarSubmissaoEnviada(UUID discenteId) {
        Discente discente = discenteRepository.findById(discenteId).orElse(null);
        if (discente == null) return;

        List<String> destinatarios = destinatarioRepository.buscarEmailsPorPerfis(PERFIS_COORDENACAO);
        if (destinatarios.isEmpty()) {
            log.warn("Submissão de {} sem destinatários: nenhum coordenador com e-mail cadastrado.",
                    discente.getMatricula());
            return;
        }

        String corpo = montadorEmail.montar(
                "Nova submissão para análise",
                "Olá,",
                List.of(
                        "O discente <strong>" + escapar(discente.getNome()) + "</strong> (matrícula "
                                + escapar(discente.getMatricula()) + ") enviou o conjunto de "
                                + "atividades complementares para análise.",
                        "Acesse a plataforma para conferir as atividades e os comprovantes."
                ),
                "Ver submissões", urlBase + "/usuario/submissoes",
                "Você recebeu esta mensagem por ser responsável pela coordenação do curso.");

        for (String email : destinatarios) {
            enfileirar(TipoNotificacao.SUBMISSAO_ENVIADA, email,
                    TipoNotificacao.SUBMISSAO_ENVIADA.getAssunto(), corpo);
        }
    }

    @Override
    @Transactional
    public void notificarValidacaoConcluida(UUID discenteId, String resumo) {
        Discente discente = discenteRepository.findById(discenteId).orElse(null);
        if (discente == null || discente.getEmail() == null) return;

        String corpo = montadorEmail.montar(
                "Sua submissão foi analisada",
                "Olá, " + escapar(primeiroNome(discente.getNome())) + ",",
                List.of(
                        "A coordenação concluiu a análise das suas atividades complementares.",
                        resumo == null ? "Acesse a plataforma para ver o resultado."
                                : escapar(resumo)
                ),
                "Ver minhas atividades", urlBase + "/discente/atividades",
                null);

        enfileirar(TipoNotificacao.VALIDACAO_CONCLUIDA, discente.getEmail(),
                TipoNotificacao.VALIDACAO_CONCLUIDA.getAssunto(), corpo);
    }

    @Override
    @Transactional
    public void notificarAtividadeDevolvida(UUID discenteId, String atividade, String motivo) {
        Discente discente = discenteRepository.findById(discenteId).orElse(null);
        if (discente == null || discente.getEmail() == null) return;

        String corpo = montadorEmail.montar(
                "Atividade devolvida para correção",
                "Olá, " + escapar(primeiroNome(discente.getNome())) + ",",
                List.of(
                        "A atividade <strong>" + escapar(atividade) + "</strong> foi devolvida "
                                + "para correção pela coordenação.",
                        "Motivo informado: " + escapar(motivo),
                        "Ajuste o registro na plataforma e reenvie para nova análise."
                ),
                "Corrigir atividade", urlBase + "/discente/atividades",
                null);

        enfileirar(TipoNotificacao.ATIVIDADE_DEVOLVIDA, discente.getEmail(),
                TipoNotificacao.ATIVIDADE_DEVOLVIDA.getAssunto(), corpo);
    }

    // ────────────────────────────────────────────────────────────────────
    // Fila
    // ────────────────────────────────────────────────────────────────────

    /**
     * Grava a mensagem na fila. Participa da transação de quem chamou: se a
     * operação principal falhar, a notificação não é criada.
     */
    private void enfileirar(TipoNotificacao tipo, String destinatario,
                            String assunto, String corpo) {
        notificacaoRepository.save(Notificacao.builder()
                .tipo(tipo)
                .status(StatusNotificacao.PENDENTE)
                .destinatario(destinatario)
                .assunto(assunto)
                .corpo(corpo)
                .tentativas(0)
                .build());
    }

    /**
     * Envia as mensagens pendentes.
     *
     * Cada mensagem é tratada em transação própria (REQUIRES_NEW, no método
     * auxiliar), de modo que a falha de uma não desfaz o registro das demais.
     *
     * @return quantas foram enviadas com sucesso
     */
    @Override
    @Transactional(readOnly = true)
    public int processarFila() {
        List<Notificacao> pendentes = notificacaoRepository
                .findByStatusAndTentativasLessThanOrderByCriadoEmAsc(
                        StatusNotificacao.PENDENTE, maxTentativas,
                        PageRequest.of(0, tamanhoLote));

        int enviadas = 0;
        for (Notificacao n : pendentes) {
            if (entregador.entregar(n.getId())) enviadas++;
        }
        return enviadas;
    }

    // ────────────────────────────────────────────────────────────────────

    /** Escapa o conteúdo dinâmico, já que o corpo é HTML. */
    private String escapar(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;")
                    .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String primeiroNome(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) return "";
        return nomeCompleto.trim().split("\\s+")[0];
    }
}
