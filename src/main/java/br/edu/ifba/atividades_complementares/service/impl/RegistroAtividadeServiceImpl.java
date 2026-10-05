package br.edu.ifba.atividades_complementares.service.impl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.request.RegistroAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.ProgressoBarema;
import br.edu.ifba.atividades_complementares.dto.response.ProgressoCategoria;
import br.edu.ifba.atividades_complementares.dto.response.RegistroAtividadeResponse;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoResponse;
import br.edu.ifba.atividades_complementares.dto.response.TipoDisponivelResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.ComprovanteRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import br.edu.ifba.atividades_complementares.service.RegistroAtividadeService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RegistroAtividadeServiceImpl implements RegistroAtividadeService {

    private final RegistroAtividadeRepository registroRepository;
    private final ComprovanteRepository comprovanteRepository;
    private final DiscenteRepository discenteRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    private final BaremaCategoriaRepository baremaCategoriaRepository;
    private final SubmissaoRepository submissaoRepository;
    private final ArmazenamentoArquivoService armazenamento;
    private final NotificacaoService notificacaoService;

    private static final List<StatusRegistro> STATUS_QUE_CONTAM =
            List.of(StatusRegistro.PENDENTE, StatusRegistro.APROVADA,
                    StatusRegistro.DEVOLVIDA);

    private static final List<StatusSubmissao> SUBMISSOES_EM_ABERTO =
            List.of(StatusSubmissao.PRE_ANALISE,
                    StatusSubmissao.EM_CONFERENCIA,
                    StatusSubmissao.EM_ANALISE);
    private static final int MAX_COMPROVANTES_POR_REGISTRO = 10;

    // ────────────────────────────────────────────────────────────────────────
    // Consultas
    // ────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<TipoDisponivelResponse> listarTiposDisponiveis(UUID discenteId) {
        Barema barema = baremaDoDiscente(discenteId);

        // Utilizações já consumidas por tipo (soma, não contagem)
        Map<UUID, Long> usosPorTipo = new HashMap<>();
        for (Object[] linha : registroRepository.contarPorTipo(discenteId, STATUS_QUE_CONTAM)) {
            usosPorTipo.put((UUID) linha[0], ((Number) linha[1]).longValue());
        }

        Map<UUID, Integer> ordemCategoria = ordemDasCategorias(barema.getId());

        List<BaremaTipoAtividade> vinculos =
                new ArrayList<>(baremaTipoAtividadeRepository.buscarDoBaremaComDetalhes(barema.getId()));

        // Ordena por posição da categoria e depois pela posição do tipo dentro
        // dela — a mesma ordem da tela de configuração do barema.
        vinculos.sort(Comparator
                .comparingInt((BaremaTipoAtividade bt) ->
                        ordemCategoria.getOrDefault(categoriaDe(bt.getTipoAtividade()), Integer.MAX_VALUE))
                .thenComparingInt(bt -> bt.getOrdemExibicao() == null
                        ? Integer.MAX_VALUE : bt.getOrdemExibicao()));

        List<TipoDisponivelResponse> lista = new ArrayList<>();
        for (BaremaTipoAtividade vinculo : vinculos) {
            TipoAtividade tipo = vinculo.getTipoAtividade();
            UUID tipoId = tipo.getId();

            lista.add(new TipoDisponivelResponse(
                    tipoId,
                    tipo.getDescricao(),
                    tipo.getBreadcrumb(),
                    categoriaDe(tipo),
                    nomeCategoriaDe(tipo),
                    tipo.getSubcategoria() != null ? tipo.getSubcategoria().getId() : null,
                    tipo.getSubcategoria() != null ? tipo.getSubcategoria().getNome() : null,
                    vinculo.getUnidade().getDescricao(),
                    vinculo.getValorPorRegistro(),
                    vinculo.getMaxUtilizacoes(),
                    usosPorTipo.getOrDefault(tipoId, 0L),
                    vinculo.getMaximoTotal()
            ));
        }
        return lista;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroAtividadeResponse> listarDoDiscente(UUID discenteId) {
        return registroRepository.buscarDoDiscente(discenteId)
                .stream()
                .map(RegistroAtividadeResponse::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistroAtividadeResponse buscar(UUID registroId, UUID discenteId) {
        return RegistroAtividadeResponse.de(carregarDoDiscente(registroId, discenteId));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Progresso no barema
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Calcula o progresso respeitando o teto de cada categoria: horas
     * registradas acima do limite de uma categoria não entram na conta da
     * integralização.
     */
    @Override
    @Transactional(readOnly = true)
    public ProgressoBarema obterProgresso(UUID discenteId) {
        Discente discente = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", discenteId.toString()));
        Barema barema = discente.getBarema();
        if (barema == null) {
            throw new NegocioException(
                    "Você ainda não possui um barema vinculado. Procure a coordenação do curso.");
        }

        List<BaremaCategoria> categoriasBarema =
                new ArrayList<>(baremaCategoriaRepository.findByBaremaId(barema.getId()));
        categoriasBarema.sort(Comparator.comparingInt(bc ->
                bc.getOrdemExibicao() == null ? Integer.MAX_VALUE : bc.getOrdemExibicao()));

        Map<UUID, int[]> acumulado = new LinkedHashMap<>();  // [horas, quantidade de registros]
        int totalAtividades = 0;

        for (RegistroAtividade r : registroRepository.buscarDoDiscente(discenteId)) {
            totalAtividades++;
            if (!r.getStatus().contaParaLimite()) continue;   // rejeitadas não contam

            UUID catId = categoriaDe(r.getTipoAtividade());
            if (catId == null) continue;

            int[] atual = acumulado.computeIfAbsent(catId, k -> new int[]{0, 0});
            atual[0] += (r.getValorComputado() == null ? 0 : r.getValorComputado());
            atual[1] += 1;
        }

        List<ProgressoCategoria> detalhe = new ArrayList<>();
        int horasCadastradas = 0;
        int horasAproveitadas = 0;
        int categoriasPontuadas = 0;

        for (BaremaCategoria bc : categoriasBarema) {
            UUID catId = bc.getCategoria().getId();
            int[] dados = acumulado.getOrDefault(catId, new int[]{0, 0});
            int teto = bc.getHorasMaximas() == null ? 0 : bc.getHorasMaximas();
            int aproveitadas = Math.min(dados[0], teto);

            horasCadastradas += dados[0];
            horasAproveitadas += aproveitadas;
            if (aproveitadas > 0) categoriasPontuadas++;

            detalhe.add(new ProgressoCategoria(
                    catId, bc.getCategoria().getNome(),
                    dados[0], aproveitadas, teto, dados[1]));
        }

        int exigidas = barema.getHorasTotaisExigidas() == null ? 0 : barema.getHorasTotaisExigidas();
        int minimo = barema.getMinimoCategorias() == null ? 0 : barema.getMinimoCategorias();

        List<String> pendencias = new ArrayList<>();
        if (totalAtividades == 0) {
            pendencias.add("Registre ao menos uma atividade.");
        }
        if (horasAproveitadas < exigidas) {
            pendencias.add("Faltam " + (exigidas - horasAproveitadas)
                    + "h para completar as " + exigidas + "h exigidas.");
        }
        if (categoriasPontuadas < minimo) {
            int faltam = minimo - categoriasPontuadas;
            pendencias.add("Pontue em mais " + faltam + " categoria"
                    + (faltam > 1 ? "s" : "") + " (mínimo de " + minimo + ").");
        }

        return new ProgressoBarema(
                barema.getNome(), horasCadastradas, horasAproveitadas, exigidas,
                categoriasPontuadas, minimo, totalAtividades, detalhe, pendencias);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Submissão
    // ────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public Optional<SubmissaoResponse> submissaoEmAberto(UUID discenteId) {
        return submissaoRepository.buscarEmAberto(discenteId, SUBMISSOES_EM_ABERTO)
                .map(SubmissaoResponse::de);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissaoResponse> historicoSubmissoes(UUID discenteId) {
        return submissaoRepository.findByDiscenteIdOrderByCriadoEmDesc(discenteId)
                .stream()
                .map(SubmissaoResponse::de)
                .toList();
    }

    @Override
    @Transactional
    public SubmissaoResponse enviarSubmissao(UUID discenteId) {
        Discente discente = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", discenteId.toString()));

        if (submissaoRepository.buscarEmAberto(discenteId, SUBMISSOES_EM_ABERTO).isPresent()) {
            throw new NegocioException(
                    "Você já possui uma submissão aguardando análise da coordenação.");
        }

        // Percurso encerrado: o parecer já foi emitido e não se envia outro
        // conjunto. Correções só acontecem por devolução.
        submissaoRepository.buscarPorStatus(discenteId, StatusSubmissao.CONCLUIDA)
                .ifPresent(concluida -> {
                    throw new NegocioException(
                            "Suas atividades complementares já foram concluídas e o "
                            + "parecer foi emitido. Não é possível enviar uma nova "
                            + "submissão.");
                });

        ProgressoBarema progresso = obterProgresso(discenteId);
        if (!progresso.isRequisitosAtendidos()) {
            throw new NegocioException(
                    "Os requisitos do barema ainda não foram cumpridos: "
                    + String.join(" ", progresso.pendencias()));
        }

        // Se houver uma submissão devolvida, o reenvio reaproveita o mesmo
        // registro: o histórico fica contínuo, sem duplicar a submissão.
        Submissao submissao = submissaoRepository
                .buscarPorStatus(discenteId, StatusSubmissao.DEVOLVIDA)
                .orElseGet(() -> Submissao.builder()
                        .discente(discente)
                        .build());

        submissao.setStatus(StatusSubmissao.PRE_ANALISE);
        submissao.setHorasNoEnvio(progresso.horasAproveitadas());
        submissao.setCategoriasNoEnvio(progresso.categoriasPontuadas());
        submissao.setTotalAtividades(progresso.totalAtividades());
        submissao.reiniciarCiclo();
 
        // O reenvio recomeça a triagem: todo comprovante volta a pendente,
        // inclusive os já aprovados na rodada anterior.
        for (RegistroAtividade r : registroRepository.buscarDoDiscente(discenteId)) {
            r.getComprovantes().forEach(Comprovante::reiniciarTriagem);
            registroRepository.save(r);
        }
 
        Submissao salva = submissaoRepository.save(submissao);

        // Enfileira o aviso à coordenação. Participa desta transação: se o
        // envio da submissão falhar, a notificação também não é criada.
        notificacaoService.notificarSubmissaoEnviada(discenteId);

        return SubmissaoResponse.de(salva);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Criação de registro
    // ────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public RegistroAtividadeResponse registrar(UUID discenteId,
                                               RegistroAtividadeRequest request,
                                               List<MultipartFile> comprovantes) {
        Discente discente = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", discenteId.toString()));
        Barema barema = discente.getBarema();
        if (barema == null) {
            throw new NegocioException(
                    "Você ainda não possui um barema vinculado. Procure a coordenação do curso.");
        }

        garantirSemSubmissaoEmAberto(discenteId);

        List<MultipartFile> arquivos = apenasPreenchidos(comprovantes);
        if (arquivos.isEmpty()) {
            throw new NegocioException("Anexe ao menos um comprovante da atividade.");
        }
        validarQuantidadeDeArquivos(arquivos.size());
        validarPeriodo(request.getDataInicio(), request.getDataFim(), discente);

        BaremaTipoAtividade vinculo = baremaTipoAtividadeRepository
                .findById(new BaremaTipoAtividadeId(barema.getId(), request.getTipoAtividadeId()))
                .orElseThrow(() -> new NegocioException(
                        "Este tipo de atividade não faz parte do seu barema."));

        int quantidade = quantidadeValida(request.getQuantidadeUtilizacoes());

        // O limite considera a SOMA das utilizações, não a contagem de registros
        long jaUsou = registroRepository.somarUtilizacoes(
                discenteId, request.getTipoAtividadeId(), STATUS_QUE_CONTAM);
        validarLimite(jaUsou, quantidade, vinculo);

        RegistroAtividade registro = RegistroAtividade.builder()
                .discente(discente)
                .tipoAtividade(vinculo.getTipoAtividade())
                .barema(barema)
                .descricao(request.getDescricao().trim())
                .dataInicio(request.getDataInicio())
                .dataFim(request.getDataFim())
                .quantidadeUtilizacoes(quantidade)
                .valorComputado(vinculo.getValorPorRegistro() * quantidade)
                .status(StatusRegistro.PENDENTE)
                .build();

        anexarArquivos(registro, arquivos);

        return RegistroAtividadeResponse.de(registroRepository.save(registro));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Edição e exclusão
    // ────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public RegistroAtividadeResponse atualizar(UUID registroId,
                                               UUID discenteId,
                                               RegistroAtividadeRequest request,
                                               List<MultipartFile> novosComprovantes) {
        RegistroAtividade registro = carregarDoDiscente(registroId, discenteId);
        garantirEditavel(registro);
        garantirSemSubmissaoEmAberto(discenteId);
        validarPeriodo(request.getDataInicio(), request.getDataFim(), registro.getDiscente());

        List<MultipartFile> arquivos = apenasPreenchidos(novosComprovantes);
        validarQuantidadeDeArquivos(registro.getComprovantes().size() + arquivos.size());

        int quantidade = quantidadeValida(request.getQuantidadeUtilizacoes());

        BaremaTipoAtividade vinculo = baremaTipoAtividadeRepository
                .findById(new BaremaTipoAtividadeId(
                        registro.getBarema().getId(), registro.getTipoAtividade().getId()))
                .orElseThrow(() -> new NegocioException(
                        "Este tipo de atividade não faz mais parte do seu barema."));

        // Revalida o limite desconsiderando este próprio registro, para que a
        // quantidade atual dele não conte contra a nova quantidade informada.
        long outros = registroRepository.somarUtilizacoesExceto(
                discenteId, registro.getTipoAtividade().getId(), STATUS_QUE_CONTAM, registroId);
        validarLimite(outros, quantidade, vinculo);

        registro.setQuantidadeUtilizacoes(quantidade);
        registro.setValorComputado(vinculo.getValorPorRegistro() * quantidade);
        registro.setDescricao(request.getDescricao().trim());
        registro.setDataInicio(request.getDataInicio());
        registro.setDataFim(request.getDataFim());
        if (registro.getStatus() == StatusRegistro.DEVOLVIDA) {
            registro.setStatus(StatusRegistro.PENDENTE);
            registro.limparAvaliacao();
        }

        if (!arquivos.isEmpty()) {
            anexarArquivos(registro, arquivos);
        }

        return RegistroAtividadeResponse.de(registroRepository.save(registro));
    }

    @Override
    @Transactional
    public void excluir(UUID registroId, UUID discenteId) {
        RegistroAtividade registro = carregarDoDiscente(registroId, discenteId);
        garantirEditavel(registro);
        garantirSemSubmissaoEmAberto(discenteId);

        List<String> arquivos = registro.getComprovantes().stream()
                .map(Comprovante::getNomeArmazenado)
                .toList();

        registroRepository.delete(registro);
        registroRepository.flush();

        arquivos.forEach(armazenamento::excluir);
    }

    @Override
    @Transactional
    public void excluirComprovante(UUID comprovanteId, UUID discenteId) {
        Comprovante comprovante = comprovanteRepository
                .buscarDoDiscentePorId(comprovanteId, discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Comprovante", comprovanteId.toString()));

        RegistroAtividade registro = comprovante.getRegistroAtividade();
        garantirEditavel(registro);
        garantirSemSubmissaoEmAberto(discenteId);

        if (registro.getComprovantes().size() <= 1) {
            throw new NegocioException(
                    "O registro precisa manter ao menos um comprovante. "
                    + "Anexe outro antes de remover este.");
        }

        String nomeArmazenado = comprovante.getNomeArmazenado();
        registro.getComprovantes().remove(comprovante);
        registroRepository.save(registro);
        registroRepository.flush();

        armazenamento.excluir(nomeArmazenado);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Apoio
    // ────────────────────────────────────────────────────────────────────────

    /** Rejeita quantidade ausente ou menor que 1. */
    private int quantidadeValida(Integer informada) {
        if (informada == null || informada < 1) {
            throw new NegocioException("A quantidade de utilizações deve ser ao menos 1.");
        }
        return informada;
    }

    /**
     * Garante que a soma das utilizações não ultrapasse o máximo do barema.
     * A mensagem informa o saldo, para o discente saber quanto ainda cabe.
     */
    private void validarLimite(long jaUsadas, int novas, BaremaTipoAtividade vinculo) {
        int maximo = vinculo.getMaxUtilizacoes();
        long restantes = maximo - jaUsadas;

        if (restantes <= 0) {
            throw new NegocioException(
                    "Você já atingiu o limite de " + maximo
                    + " utilização(ões) para este tipo de atividade.");
        }
        if (novas > restantes) {
            throw new NegocioException(
                    "Você informou " + novas + " utilização(ões), mas ainda pode registrar apenas "
                    + restantes + " de um total de " + maximo + " para este tipo.");
        }
    }

    /** Categoria de um tipo: direta ou herdada da subcategoria. */
    private static UUID categoriaDe(TipoAtividade tipo) {
        if (tipo.getSubcategoria() != null) {
            return tipo.getSubcategoria().getCategoria().getId();
        }
        return tipo.getCategoria() != null ? tipo.getCategoria().getId() : null;
    }

    private static String nomeCategoriaDe(TipoAtividade tipo) {
        if (tipo.getSubcategoria() != null) {
            return tipo.getSubcategoria().getCategoria().getNome();
        }
        return tipo.getCategoria() != null ? tipo.getCategoria().getNome() : null;
    }

    private Map<UUID, Integer> ordemDasCategorias(UUID baremaId) {
        Map<UUID, Integer> mapa = new HashMap<>();
        for (BaremaCategoria bc : baremaCategoriaRepository.findByBaremaId(baremaId)) {
            mapa.put(bc.getCategoria().getId(),
                    bc.getOrdemExibicao() == null ? Integer.MAX_VALUE : bc.getOrdemExibicao());
        }
        return mapa;
    }

    private Barema baremaDoDiscente(UUID discenteId) {
        Discente discente = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", discenteId.toString()));
        Barema barema = discente.getBarema();
        if (barema == null) {
            throw new NegocioException(
                    "Você ainda não possui um barema vinculado. Procure a coordenação do curso.");
        }
        return barema;
    }

    private RegistroAtividade carregarDoDiscente(UUID registroId, UUID discenteId) {
        return registroRepository.buscarDoDiscentePorId(registroId, discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Registro de atividade", registroId.toString()));
    }

    private void garantirEditavel(RegistroAtividade registro) {
        if (!registro.isEditavel()) {
            throw new NegocioException(
                    "Este registro já foi analisado e não pode mais ser alterado.");
        }
    }

    private void garantirSemSubmissaoEmAberto(UUID discenteId) {
        if (submissaoRepository.buscarEmAberto(discenteId, SUBMISSOES_EM_ABERTO).isPresent()) {
            throw new NegocioException(
                    "Sua submissão está em análise. Aguarde o retorno da coordenação "
                    + "antes de alterar suas atividades.");
        }
    }

    /**
     * Valida o período informado. A data de término é opcional: quando ausente,
     * a atividade é entendida como tendo ocorrido em um único dia.
     */
    private void validarPeriodo(LocalDate inicio, LocalDate fim, Discente discente) {
        LocalDate hoje = LocalDate.now();

        if (inicio == null) {
            throw new NegocioException("Informe a data de início da atividade.");
        }
        if (inicio.isAfter(hoje)) {
            throw new NegocioException("A data de início não pode estar no futuro.");
        }
        if (discente != null && discente.anteriorAMatricula(inicio)) {
            throw new NegocioException(
                    "A atividade começou em "
                    + inicio.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ", antes da sua matrícula no curso em "
                    + discente.getDataMatricula()
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ". Só podem ser registradas atividades realizadas a partir "
                    + "do ingresso.");
        }
        if (fim != null) {
            if (fim.isBefore(inicio)) {
                throw new NegocioException(
                        "A data de término não pode ser anterior à data de início.");
            }
            if (fim.isAfter(hoje)) {
                throw new NegocioException("A data de término não pode estar no futuro.");
            }
        }
    }

    private void validarQuantidadeDeArquivos(int total) {
        if (total > MAX_COMPROVANTES_POR_REGISTRO) {
            throw new NegocioException(
                    "Cada registro aceita no máximo " + MAX_COMPROVANTES_POR_REGISTRO
                    + " comprovantes.");
        }
    }

    /** O input de arquivo vem com entradas vazias quando nada é escolhido. */
    private List<MultipartFile> apenasPreenchidos(List<MultipartFile> arquivos) {
        if (arquivos == null) return List.of();
        return arquivos.stream()
                .filter(a -> a != null && !a.isEmpty())
                .toList();
    }

    /**
     * Grava os arquivos e os associa ao registro. Se algo falhar no meio,
     * remove do disco os que já haviam sido gravados — a transação desfaz o
     * banco, mas os arquivos precisam ser limpos na mão.
     */
    private void anexarArquivos(RegistroAtividade registro, List<MultipartFile> arquivos) {
        List<String> gravados = new ArrayList<>();
        try {
            for (MultipartFile arquivo : arquivos) {
                String nomeArmazenado = armazenamento.armazenar(arquivo);
                gravados.add(nomeArmazenado);

                Comprovante comprovante = Comprovante.builder()
                        .nomeOriginal(ArmazenamentoArquivoServiceImpl
                                .nomeSeguro(arquivo.getOriginalFilename()))
                        .nomeArmazenado(nomeArmazenado)
                        .tipoConteudo(arquivo.getContentType())
                        .tamanhoBytes(arquivo.getSize())
                        .build();
                registro.adicionarComprovante(comprovante);
            }
        } catch (RuntimeException ex) {
            gravados.forEach(armazenamento::excluir);
            throw ex;
        }
    }
}
