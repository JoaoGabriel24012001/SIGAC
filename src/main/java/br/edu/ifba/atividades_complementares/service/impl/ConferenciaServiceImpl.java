package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.response.ComprovanteTriagemResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoResponse;
import br.edu.ifba.atividades_complementares.dto.response.TriagemResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.AcaoComprovante;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.ComprovanteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import br.edu.ifba.atividades_complementares.service.ConferenciaService;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConferenciaServiceImpl implements ConferenciaService {

    private final SubmissaoRepository submissaoRepository;
    private final ComprovanteRepository comprovanteRepository;
    private final RegistroAtividadeRepository registroRepository;
    private final UsuarioRepository usuarioRepository;
    private final ApuradorBarema apurador;
    private final ArmazenamentoArquivoService armazenamento;
    private final NotificacaoService notificacaoService;

    // ────────────────────────────────────────────────────────────────────
    // Consulta
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public TriagemResponse detalhar(UUID submissaoId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        UUID discenteId = submissao.getDiscente().getId();

        List<Comprovante> todos = comprovanteRepository.listarDoDiscente(discenteId);

        int pendentes = 0, conferidos = 0, emConferencia = 0, rejeitados = 0;
        for (Comprovante c : todos) {
            switch (c.getStatus()) {
                case PENDENTE -> pendentes++;
                case CONFERIDO -> conferidos++;
                case EM_CONFERENCIA -> emConferencia++;
                case REJEITADO -> rejeitados++;
            }
        }

        // Na conferência só interessam os encaminhados e os já decididos nela
        boolean ehConferencia = submissao.getStatus() == StatusSubmissao.EM_CONFERENCIA;
        List<ComprovanteTriagemResponse> exibidos = todos.stream()
                .filter(c -> !ehConferencia
                        || c.getStatus() == StatusComprovante.EM_CONFERENCIA
                        || c.getStatus() == StatusComprovante.REJEITADO)
                .map(ComprovanteTriagemResponse::de)
                .toList();

        // Quanto sobra de barema considerando só atividades que ainda têm prova
        var resultado = apurarComComprovacao(submissao);

        return new TriagemResponse(
                SubmissaoResponse.de(submissao),
                submissao.getStatus().name(),
                exibidos,
                pendentes, conferidos, emConferencia, rejeitados,
                resultado.pendencias(),
                resultado.horas(), resultado.categorias(),
                resultado.horasExigidas(), resultado.minimoCategorias());
    }

    // ────────────────────────────────────────────────────────────────────
    // Decisão sobre um comprovante
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void decidirComprovante(UUID submissaoId, UUID comprovanteId,
                                   AcaoComprovante acao, String observacao, UUID usuarioId) {
        Submissao submissao = carregarSubmissao(submissaoId);
        StatusSubmissao etapa = submissao.getStatus();

        if (!etapa.isTriagem()) {
            throw new NegocioException(
                    "Esta submissão não está em triagem de comprovantes.");
        }

        // Cada etapa admite ações próprias
        boolean permitida = (etapa == StatusSubmissao.PRE_ANALISE)
                ? acao.isDaPreAnalise()
                : acao.isDaConferencia();
        if (!permitida) {
            throw new NegocioException(
                    "Esta ação não é permitida na etapa de " + etapa.getDescricao() + ".");
        }

        String motivo = (observacao == null) ? null : observacao.trim();
        if (acao.isExigeObservacao() && (motivo == null || motivo.isBlank())) {
            throw new NegocioException(
                    "Informe o motivo ao encaminhar para conferência ou rejeitar.");
        }

        Comprovante comprovante = carregarComprovanteDaSubmissao(comprovanteId, submissao);

        // Na conferência, só os encaminhados podem ser decididos
        if (etapa == StatusSubmissao.EM_CONFERENCIA
                && comprovante.getStatus() == StatusComprovante.PENDENTE) {
            throw new NegocioException(
                    "Este comprovante não foi encaminhado para conferência.");
        }

        comprovante.registrarDecisao(acao.getStatusResultante(), motivo, buscarUsuario(usuarioId));
        comprovanteRepository.save(comprovante);
    }

    // ────────────────────────────────────────────────────────────────────
    // Conclusão das etapas
    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void concluirPreAnalise(UUID submissaoId, UUID avaliadorId) {
        Submissao submissao = carregarSubmissao(submissaoId);

        if (submissao.getStatus() != StatusSubmissao.PRE_ANALISE) {
            throw new NegocioException("Esta submissão não está em pré-análise.");
        }

        List<Comprovante> todos = comprovanteRepository
                .listarDoDiscente(submissao.getDiscente().getId());

        if (todos.isEmpty()) {
            throw new NegocioException("Esta submissão não possui comprovantes.");
        }

        long pendentes = todos.stream().filter(c -> c.getStatus().isPendente()).count();
        if (pendentes > 0) {
            throw new NegocioException(
                    "Ainda há " + pendentes + " comprovante(s) sem decisão. "
                    + "Avalie todos antes de concluir a pré-análise.");
        }

        submissao.registrarPreAnalise(buscarUsuario(avaliadorId));

        long encaminhados = todos.stream()
                .filter(c -> c.getStatus().isAguardandoConferencia()).count();

        submissao.setStatus(encaminhados > 0
                ? StatusSubmissao.EM_CONFERENCIA
                : StatusSubmissao.EM_ANALISE);

        submissaoRepository.save(submissao);
    }

    @Override
    @Transactional
    public void concluirConferencia(UUID submissaoId, UUID conferenteId) {
        Submissao submissao = carregarSubmissao(submissaoId);

        if (submissao.getStatus() != StatusSubmissao.EM_CONFERENCIA) {
            throw new NegocioException("Esta submissão não está em conferência.");
        }

        List<Comprovante> todos = comprovanteRepository
                .listarDoDiscente(submissao.getDiscente().getId());

        long aguardando = todos.stream()
                .filter(c -> c.getStatus().isAguardandoConferencia()).count();
        if (aguardando > 0) {
            throw new NegocioException(
                    "Ainda há " + aguardando + " comprovante(s) aguardando decisão. "
                    + "Aprove ou rejeite todos antes de concluir a conferência.");
        }

        submissao.registrarConferencia(buscarUsuario(conferenteId));

        // Uma atividade sem nenhum comprovante válido perdeu a comprovação.
        // Se, sem ela, o barema deixa de fechar, a submissão volta ao discente.
        var resultado = apurarComComprovacao(submissao);

        if (resultado.requisitosAtendidos()) {
            submissao.setStatus(StatusSubmissao.EM_ANALISE);
            submissaoRepository.save(submissao);
            return;
        }

        submissao.setStatus(StatusSubmissao.DEVOLVIDA);
        submissaoRepository.save(submissao);

        long rejeitados = todos.stream().filter(Comprovante::isRejeitado).count();

        notificacaoService.notificarAtividadeDevolvida(
                submissao.getDiscente().getId(),
                rejeitados + " comprovante(s)",
                "Após a conferência, suas atividades não cumprem mais o barema: "
                + String.join(" ", resultado.pendencias())
                + " Anexe novos comprovantes válidos e envie novamente.");
    }

    // ────────────────────────────────────────────────────────────────────
    // Remoção de comprovante
    // ────────────────────────────────────────────────────────────────────

    /**
     * Remove um comprovante pela equipe institucional.
     *
     * O registro precisa manter ao menos um: sem nenhum, a atividade ficaria
     * sem prova e o discente não teria como saber o que corrigir.
     */
    @Override
    @Transactional
    public void removerComprovante(UUID submissaoId, UUID comprovanteId, UUID usuarioId) {
        Submissao submissao = carregarSubmissao(submissaoId);

        if (submissao.getStatus().isEncerrada()) {
            throw new NegocioException(
                    "Esta submissão já foi encerrada e não aceita alterações.");
        }

        Comprovante comprovante = carregarComprovanteDaSubmissao(comprovanteId, submissao);
        RegistroAtividade registro = comprovante.getRegistroAtividade();

        RegistroAtividade completo = registroRepository
                .buscarDoDiscentePorId(registro.getId(), submissao.getDiscente().getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Registro de atividade", registro.getId().toString()));

        if (completo.getComprovantes().size() <= 1) {
            throw new NegocioException(
                    "A atividade precisa manter ao menos um comprovante. "
                    + "Devolva o registro ao discente para que ele anexe outro.");
        }

        String nomeArmazenado = comprovante.getNomeArmazenado();
        completo.getComprovantes().removeIf(c -> c.getId().equals(comprovanteId));
        registroRepository.save(completo);
        registroRepository.flush();

        armazenamento.excluir(nomeArmazenado);
    }

    // ────────────────────────────────────────────────────────────────────
    // Apoio
    // ────────────────────────────────────────────────────────────────────

    /**
     * Apura o barema considerando apenas as atividades que ainda têm ao
     * menos um comprovante não rejeitado.
     *
     * Uma rejeição isolada não derruba a atividade — ela segue para a
     * análise com os comprovantes restantes, e o mérito é decidido lá.
     * Só quando todos os comprovantes de uma atividade são rejeitados é que
     * ela deixa de contar.
     */
    private ApuradorBarema.Resultado apurarComComprovacao(Submissao submissao) {
        List<RegistroAtividade> registros = registroRepository
                .buscarDoDiscente(submissao.getDiscente().getId());

        return apurador.apurar(
                submissao.getDiscente().getBarema(),
                registros,
                r -> r.getComprovantes().stream().anyMatch(c -> c.getStatus().isValido()),
                "Nenhuma atividade permaneceu com comprovação válida.");
    }

    private Submissao carregarSubmissao(UUID submissaoId) {
        return submissaoRepository.buscarComDiscente(submissaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Submissão", submissaoId.toString()));
    }

    /**
     * Garante que o comprovante pertence ao discente da submissão: sem isso,
     * trocar o identificador na requisição alcançaria arquivos de outro aluno.
     */
    private Comprovante carregarComprovanteDaSubmissao(UUID comprovanteId, Submissao submissao) {
        Comprovante c = comprovanteRepository.buscarComRegistro(comprovanteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Comprovante", comprovanteId.toString()));

        UUID dono = c.getRegistroAtividade().getDiscente().getId();
        if (!dono.equals(submissao.getDiscente().getId())) {
            throw new NegocioException(
                    "Este comprovante não pertence à submissão informada.");
        }
        return c;
    }

    private Usuario buscarUsuario(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id.toString()));
    }
}
