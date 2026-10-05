package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.AnaliseAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.request.CorrecaoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;
import br.edu.ifba.atividades_complementares.dto.response.ParticipanteAnaliseResponse;
import br.edu.ifba.atividades_complementares.dto.response.RegistroAnaliseResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoDetalheResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoResponse;
import br.edu.ifba.atividades_complementares.dto.response.TipoDisponivelResponse;
import br.edu.ifba.atividades_complementares.dto.response.ParecerSnapshot;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.AcaoAnalise;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.AnaliseAvaliadorRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.AvaliacaoService;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import br.edu.ifba.atividades_complementares.service.RegistroAtividadeService;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class AvaliacaoServiceImpl implements AvaliacaoService {

    private final SubmissaoRepository submissaoRepository;
    private final RegistroAtividadeRepository registroRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    private final AnaliseAvaliadorRepository analiseRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegistroAtividadeService registroService;
    private final NotificacaoService notificacaoService;
    private final ApuradorBarema apurador;
    private final GeradorCodigoVerificacao geradorCodigo;

    private static final List<StatusRegistro> STATUS_QUE_CONTAM =
            List.of(StatusRegistro.PENDENTE, StatusRegistro.APROVADA, StatusRegistro.DEVOLVIDA);

    /**
     * Perfis que compõem o colegiado de análise.
     * O Coordenador não integra a comissão: cabe a ele a configuração dos
     * baremas e a gestão dos usuários.
     */
    private static final List<PerfilUsuario> PERFIS_AVALIADORES =
            List.of(PerfilUsuario.AVALIADOR);

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();        

    // ────────────────────────────────────────────────────────────────────
    // Consulta
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SubmissaoDetalheResponse detalhar(UUID submissaoId, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirParticipantes(submissao);

        List<RegistroAnaliseResponse> registros = registroRepository
                .buscarDoDiscente(submissao.getDiscente().getId())
                .stream()
                .map(RegistroAnaliseResponse::de)
                .toList();

        int pendentes = 0, aprovadas = 0, rejeitadas = 0, devolvidas = 0;
        for (RegistroAnaliseResponse r : registros) {
            switch (StatusRegistro.valueOf(r.status())) {
                case PENDENTE -> pendentes++;
                case APROVADA -> aprovadas++;
                case REJEITADA -> rejeitadas++;
                case DEVOLVIDA -> devolvidas++;
            }
        }

        var apuracao = apurarAprovadas(submissao);

        List<AnaliseAvaliador> analises = analiseRepository.listarDaSubmissao(submissaoId);
        List<ParticipanteAnaliseResponse> participantes = analises.stream()
                .map(ParticipanteAnaliseResponse::de)
                .toList();

        boolean minhaConcluida = avaliadorId != null && analises.stream()
                .anyMatch(a -> a.getAvaliador().getId().equals(avaliadorId) && a.isConcluida());

        boolean todosAssinaram = !analises.isEmpty()
                && analises.stream().allMatch(AnaliseAvaliador::isResolvida);

        return new SubmissaoDetalheResponse(
                SubmissaoResponse.de(submissao), registros, participantes,
                pendentes, aprovadas, rejeitadas, devolvidas,
                apuracao.horas(), apuracao.categorias(),
                apuracao.horasExigidas(), apuracao.minimoCategorias(),
                apuracao.pendencias(), minhaConcluida, todosAssinaram);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoDisponivelResponse> tiposDoBaremaDoDiscente(UUID submissaoId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        return registroService.listarTiposDisponiveis(submissao.getDiscente().getId());
    }

    // ────────────────────────────────────────────────────────────────────
    // Decisões sobre as atividades
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void analisar(UUID submissaoId, AnaliseAtividadeRequest request, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);
        garantirParticipante(submissaoId, avaliadorId);

        AcaoAnalise acao = request.getAcao();
        String justificativa = request.getJustificativa() == null
                ? null : request.getJustificativa().trim();

        if (acao.isExigeJustificativa() && (justificativa == null || justificativa.isBlank())) {
            throw new NegocioException(
                    "Informe a justificativa ao rejeitar ou devolver uma atividade.");
        }

        RegistroAtividade registro = carregarRegistroDaSubmissao(request.getRegistroId(), submissao);

        registro.setStatus(acao.getStatusResultante());
        registro.setObservacaoAvaliador(justificativa);
        registro.registrarAvaliacao(buscarUsuario(avaliadorId));
        registroRepository.save(registro);

        reabrirAssinaturasDosDemais(submissaoId, avaliadorId);
    }

    /**
     * Reclassifica a atividade em outro tipo e ajusta a quantidade de
     * utilizações.
     *
     * O valor em horas vem do barema do discente para o novo tipo. O limite
     * de utilizações é conferido desconsiderando este próprio registro, para
     * que ele não bloqueie a si mesmo quando apenas a quantidade muda.
     */
    @Override
    @Transactional
    public void corrigir(UUID submissaoId, CorrecaoAtividadeRequest request, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);
        garantirParticipante(submissaoId, avaliadorId);

        RegistroAtividade registro = carregarRegistroDaSubmissao(request.getRegistroId(), submissao);
        Barema barema = registro.getBarema();

        int quantidade = request.getQuantidadeUtilizacoes();
        if (quantidade < 1) {
            throw new NegocioException("A quantidade de utilizações deve ser ao menos 1.");
        }

        BaremaTipoAtividade vinculo = baremaTipoAtividadeRepository
                .findById(new BaremaTipoAtividadeId(barema.getId(), request.getTipoAtividadeId()))
                .orElseThrow(() -> new NegocioException(
                        "O tipo escolhido não faz parte do barema deste discente."));

        long outras = registroRepository.somarUtilizacoesExceto(
                registro.getDiscente().getId(), request.getTipoAtividadeId(),
                STATUS_QUE_CONTAM, registro.getId());

        int maximo = vinculo.getMaxUtilizacoes();
        long restantes = maximo - outras;
        if (quantidade > restantes) {
            throw new NegocioException(
                    "O discente já usa " + outras + " de " + maximo + " utilizações deste tipo. "
                    + "O máximo que cabe neste registro é " + Math.max(0, restantes) + ".");
        }

        registro.preservarOriginalSeNecessario();

        Usuario avaliador = buscarUsuario(avaliadorId);
        registro.setTipoAtividade(vinculo.getTipoAtividade());
        registro.setQuantidadeUtilizacoes(quantidade);
        registro.setValorComputado(vinculo.getValorPorRegistro() * quantidade);
        registro.setCorrigidoPor(avaliador);
        registro.setCorrigidoEm(java.time.LocalDateTime.now());
        registro.setObservacaoAvaliador(request.getJustificativa().trim());
        registro.registrarAvaliacao(avaliador);

        registroRepository.save(registro);

        reabrirAssinaturasDosDemais(submissaoId, avaliadorId);
    }

    // ────────────────────────────────────────────────────────────────────
    // Assinatura individual
    // ────────────────────────────────────────────────────────────────────

    /**
     * Registra que o avaliador concluiu sua parte.
     *
     * A submissão NÃO é encerrada aqui: o encerramento é um ato separado
     * (concluirAvaliacaoFinal), de modo que o último a assinar ainda possa
     * rever alguma decisão antes de emitir o parecer.
     */
    @Override
    @Transactional
    public void concluirMinhaAnalise(UUID submissaoId, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);

        AnaliseAvaliador minha = garantirParticipante(submissaoId, avaliadorId);

        long pendentes = registroRepository.buscarDoDiscente(submissao.getDiscente().getId())
                .stream()
                .filter(r -> r.getStatus() == StatusRegistro.PENDENTE)
                .count();

        if (pendentes > 0) {
            throw new NegocioException(
                    "Ainda há " + pendentes + " atividade(s) sem decisão. "
                    + "Avalie todas antes de concluir sua análise.");
        }

        minha.concluir();
        analiseRepository.save(minha);
    }

    @Override
    @Transactional
    public void reabrirMinhaAnalise(UUID submissaoId, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);

        AnaliseAvaliador minha = garantirParticipante(submissaoId, avaliadorId);
        minha.reabrir();
        analiseRepository.save(minha);
    }

    /**
     * Dispensa um avaliador da análise desta submissão.
     *
     * Só o próprio avaliador pode se dispensar, ou o coordenador pode
     * dispensar qualquer um. Um avaliador não afasta outro da comissão.
     */
    @Override
    @Transactional
    public void dispensarAvaliador(UUID submissaoId, UUID avaliadorId,
                                   String motivo, UUID solicitanteId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);

        if (motivo == null || motivo.isBlank()) {
            throw new NegocioException("Informe o motivo da dispensa.");
        }

        Usuario solicitante = buscarUsuario(solicitanteId);
        boolean ehOProprio = solicitanteId.equals(avaliadorId);
        boolean ehCoordenador = solicitante.getPerfil() == PerfilUsuario.COORDENADOR;

        if (!ehOProprio && !ehCoordenador) {
            throw new NegocioException(
                    "Você só pode dispensar a si mesmo. Afastar outro avaliador "
                    + "da comissão é atribuição do coordenador.");
        }

        AnaliseAvaliador analise = analiseRepository
                .buscarDoAvaliador(submissaoId, avaliadorId)
                .orElseThrow(() -> new NegocioException(
                        "Este avaliador não participa da análise desta submissão."));

        long ativos = analiseRepository.listarDaSubmissao(submissaoId).stream()
                .filter(a -> !a.isDispensado())
                .count();
        if (ativos <= 1) {
            throw new NegocioException(
                    "A análise precisa de ao menos um avaliador. Não é possível dispensar o último.");
        }

        analise.dispensar(motivo.trim());
        analiseRepository.save(analise);
    }

    // ────────────────────────────────────────────────────────────────────
    // Conclusão final
    // ────────────────────────────────────────────────────────────────────

    /**
     * Encerra a avaliação e emite o parecer.
     *
     * Exige que todos os participantes tenham assinado e que nenhuma
     * atividade esteja pendente. A submissão só é CONCLUÍDA quando as
     * atividades aprovadas cumprem o barema; havendo devoluções ou
     * insuficiência, ela volta ao discente.
     */
    @Override
    @Transactional
    public void concluirAvaliacaoFinal(UUID submissaoId, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        garantirEmAnalise(submissao);
        garantirParticipante(submissaoId, avaliadorId);

        List<AnaliseAvaliador> analises = analiseRepository.listarDaSubmissao(submissaoId);
        if (analises.isEmpty()) {
            throw new NegocioException("Esta submissão não possui comissão avaliadora definida.");
        }

        List<String> faltam = analises.stream()
                .filter(a -> !a.isResolvida())
                .map(a -> a.getAvaliador().getNome())
                .toList();
        if (!faltam.isEmpty()) {
            throw new NegocioException(
                    "Ainda falta a conclusão de: " + String.join(", ", faltam) + ".");
        }

        List<RegistroAtividade> registros =
                registroRepository.buscarDoDiscente(submissao.getDiscente().getId());

        if (registros.isEmpty()) {
            throw new NegocioException("Esta submissão não possui atividades para analisar.");
        }

        long pendentes = registros.stream()
                .filter(r -> r.getStatus() == StatusRegistro.PENDENTE).count();
        if (pendentes > 0) {
            throw new NegocioException(
                    "Ainda há " + pendentes + " atividade(s) sem decisão.");
        }

        long devolvidas = registros.stream()
                .filter(r -> r.getStatus() == StatusRegistro.DEVOLVIDA).count();

        var apuracao = apurarAprovadas(submissao);

        submissao.registrarAnalise(buscarUsuario(avaliadorId));
        UUID discenteId = submissao.getDiscente().getId();

        // ── Caso 1: há atividades a corrigir ────────────────────────────
        if (devolvidas > 0) {
            submissao.setStatus(StatusSubmissao.DEVOLVIDA);
            submissaoRepository.save(submissao);

            String complemento = apuracao.requisitosAtendidos() ? ""
                    : " Atenção: mesmo com as correções, "
                      + String.join(" ", apuracao.pendencias());

            notificacaoService.notificarAtividadeDevolvida(
                    discenteId,
                    devolvidas + " atividade(s)",
                    "Acesse a plataforma para ver a observação de cada uma, corrigir e reenviar."
                    + complemento);
            return;
        }

        // ── Caso 2: nada a corrigir, mas o barema não fecha ─────────────
        if (!apuracao.requisitosAtendidos()) {
            submissao.setStatus(StatusSubmissao.DEVOLVIDA);
            submissaoRepository.save(submissao);

            notificacaoService.notificarValidacaoConcluida(discenteId,
                    "A análise foi concluída, mas as atividades aprovadas ainda não "
                    + "cumprem o barema: " + String.join(" ", apuracao.pendencias())
                    + " Registre novas atividades e envie novamente.");
            return;
        }

        // ── Caso 3: requisitos cumpridos — emite o parecer ──────────────
        submissao.setStatus(StatusSubmissao.CONCLUIDA);
        submissao.setParecerEmitidoEm(java.time.LocalDateTime.now());

        // Código único; a chance de colisão é desprezível, mas repetir até
        // achar um livre custa nada e elimina a hipótese.
        String codigo;
        do {
            codigo = geradorCodigo.gerar();
        } while (submissaoRepository.buscarPorCodigoVerificacao(codigo).isPresent());
        submissao.setCodigoVerificacao(codigo);

        // Grava a cópia do documento emitido. É ela que a conferência e a
        // reimpressão vão servir daqui em diante.
        ParecerResponse emitido = montarParecer(submissao, apuracao, codigo, true);
        submissao.setParecerSnapshot(
                JSON_MAPPER.writeValueAsString(ParecerSnapshot.de(emitido)));

        submissaoRepository.save(submissao);

        int aprovadas = (int) registros.stream()
                .filter(r -> r.getStatus() == StatusRegistro.APROVADA).count();
        int rejeitadas = (int) registros.stream()
                .filter(r -> r.getStatus() == StatusRegistro.REJEITADA).count();

        notificacaoService.notificarValidacaoConcluida(discenteId,
                "Resultado: " + aprovadas + " atividade(s) aprovada(s)"
                + (rejeitadas > 0 ? " e " + rejeitadas + " rejeitada(s)" : "")
                + ", totalizando " + apuracao.horas() + " horas aproveitadas. "
                + "O parecer já está disponível na plataforma.");
    }

/**
     * Devolve o parecer.
     *
     * Emitido, serve a cópia gravada — é o documento que circula com código
     * de verificação, e ele não pode mudar. Ainda em análise, calcula na hora
     * e marca como parcial.
     */
    @Override
    @Transactional(readOnly = true)
    public ParecerResponse gerarParecer(UUID submissaoId) {
        Submissao submissao = carregarSubmissao(submissaoId);

        if (submissao.isParecerGravado()) {
            try {
                ParecerSnapshot gravado = JSON_MAPPER.readValue(
                        submissao.getParecerSnapshot(), ParecerSnapshot.class);
                return gravado.paraResponse(
                        geradorCodigo.formatar(submissao.getCodigoVerificacao()));
            } catch (Exception ex) {
                // Cópia ilegível não pode esconder o parecer: recalcula
                throw new NegocioException(
                        "Não foi possível ler a cópia gravada do parecer: " + ex.getMessage());
            }
        }

        return montarParecer(submissao, apurarAprovadas(submissao), null, false);
    }

    /** Monta o parecer a partir da apuração. */
    private ParecerResponse montarParecer(Submissao submissao,
                                          ApuradorBarema.Resultado apuracao,
                                          String codigo,
                                          boolean definitivo) {
        return new ParecerResponse(
                submissao.getDiscente().getNome(),
                submissao.getDiscente().getMatricula(),
                submissao.getDiscente().getEmail(),
                submissao.getDiscente().getBarema() != null
                        ? submissao.getDiscente().getBarema().getNome() : null,
                apuracao.horasExigidas(),
                apuracao.minimoCategorias(),
                apuracao.horas(),
                apuracao.categorias(),
                apuracao.totalAtividades(),
                apuracao.requisitosAtendidos(),
                definitivo,
                codigo == null ? null : geradorCodigo.formatar(codigo),
                apuracao.pendencias(),
                apuracao.detalhe(),
                submissao.getAnalisadoEm(),
                submissao.getParecerEmitidoEm() != null
                        ? submissao.getParecerEmitidoEm() : java.time.LocalDateTime.now());
    }

    // ────────────────────────────────────────────────────────────────────
    // Apoio
    // ────────────────────────────────────────────────────────────────────

    /** Confere o barema considerando apenas as atividades aprovadas. */
    private ApuradorBarema.Resultado apurarAprovadas(Submissao submissao) {
        return apurador.apurar(
                submissao.getDiscente().getBarema(),
                registroRepository.buscarDoDiscente(submissao.getDiscente().getId()),
                r -> r.getStatus() == StatusRegistro.APROVADA,
                "Nenhuma atividade foi aprovada.");
    }

    /**
     * Cria a lista de participantes se ainda não existir. A comissão é
     * fixada neste momento — quem for cadastrado depois não entra nesta
     * submissão.
     */
    private void garantirParticipantes(Submissao submissao) {
        if (analiseRepository.countBySubmissaoId(submissao.getId()) > 0) return;

        List<Usuario> avaliadores = usuarioRepository.findAll().stream()
                .filter(u -> PERFIS_AVALIADORES.contains(u.getPerfil()))
                .toList();

        for (Usuario u : avaliadores) {
            analiseRepository.save(AnaliseAvaliador.builder()
                    .submissao(submissao)
                    .avaliador(u)
                    .build());
        }
    }

    /** Confirma que o avaliador integra o colegiado desta submissão. */
    private AnaliseAvaliador garantirParticipante(UUID submissaoId, UUID avaliadorId) {
        return analiseRepository.buscarDoAvaliador(submissaoId, avaliadorId)
                .orElseThrow(() -> new NegocioException(
                        "Você não integra o colegiado de análise desta submissão."));
    }

    /**
     * Uma decisão alterada depois de alguém assinar invalida aquela
     * assinatura: ela se referia a um conjunto diferente. Quem fez a
     * alteração não precisa reassinar.
     */
    private void reabrirAssinaturasDosDemais(UUID submissaoId, UUID autorId) {
        analiseRepository.reabrirDemais(submissaoId, autorId);
    }

    private Submissao carregarSubmissao(UUID submissaoId) {
        return submissaoRepository.buscarComDiscente(submissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Submissão", submissaoId.toString()));
    }

    /** As ações da análise só valem quando a submissão está nessa etapa. */
    private void garantirEmAnalise(Submissao submissao) {
        if (submissao.getStatus() != StatusSubmissao.EM_ANALISE) {
            throw new NegocioException(
                    "Esta submissão está em " + submissao.getStatus().getDescricao()
                    + " e não aceita ações de análise.");
        }
    }

    /**
     * Garante que a atividade pertence ao discente da submissão: sem isso,
     * trocar o identificador na requisição alcançaria registros de outro
     * aluno.
     */
    private RegistroAtividade carregarRegistroDaSubmissao(UUID registroId, Submissao submissao) {
        return registroRepository
                .buscarDoDiscentePorId(registroId, submissao.getDiscente().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Registro de atividade", registroId.toString()));
    }

    private Usuario buscarUsuario(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id.toString()));
    }
}
