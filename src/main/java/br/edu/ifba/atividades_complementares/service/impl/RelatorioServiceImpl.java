package br.edu.ifba.atividades_complementares.service.impl;

import java.text.Collator;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.relatorio.DetalheDiscente;
import br.edu.ifba.atividades_complementares.dto.relatorio.FiltroRelatorio;
import br.edu.ifba.atividades_complementares.dto.relatorio.MembroComissao;
import br.edu.ifba.atividades_complementares.dto.relatorio.Opcao;
import br.edu.ifba.atividades_complementares.dto.relatorio.OpcoesRelatorio;
import br.edu.ifba.atividades_complementares.dto.relatorio.PainelRelatorios;
import br.edu.ifba.atividades_complementares.dto.relatorio.Percentual;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioCategorias;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioDiscentes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioEquipe;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioSubmissoes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioTurmas;
import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioListaResponse;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.AnaliseAvaliadorRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.RelatorioRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.RelatorioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RelatorioServiceImpl implements RelatorioService {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final RelatorioRepository relatorioRepository;
    private final SubmissaoRepository submissaoRepository;
    private final RegistroAtividadeRepository registroRepository;
    private final AnaliseAvaliadorRepository analiseRepository;
    private final DiscenteRepository discenteRepository;
    private final BaremaRepository baremaRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ApuradorBarema apurador;
    private final GeradorCodigoVerificacao geradorCodigo;

    // ════════════════════════════════════════════════════════════════════
    // Visão geral
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public PainelRelatorios painel() {
        Base base = carregarBase();
        Map<UUID, List<AnaliseAvaliador>> comissoes = comissoesPorSubmissao();
        LocalDateTime agora = LocalDateTime.now();

        Map<UUID, AcumuladorBarema> porBarema = new LinkedHashMap<>();
        for (Barema b : baremaRepository.findAllByOrderByAnoPpcDesc()) {
            porBarema.put(b.getId(), new AcumuladorBarema(b));
        }

        int completos = 0, comBarema = 0, cumpridos = 0, semAtividades = 0;
        for (Discente d : base.discentes()) {
            Situacao sit = apurar(d, base);
            if (d.isCadastroCompleto()) completos++;
            if (sit.atividades() == 0) semAtividades++;
            if (d.getBarema() == null) continue;

            comBarema++;
            boolean cumprido = sit.baremaCumprido(d);
            if (cumprido) cumpridos++;
            AcumuladorBarema acc = porBarema.get(d.getBarema().getId());
            if (acc != null) acc.somar(sit, cumprido, base.submissaoDe(d));
        }

        Map<StatusSubmissao, Integer> porStatus = new EnumMap<>(StatusSubmissao.class);
        int paradas = 0, assinaturasPendentes = 0;
        for (Submissao s : base.submissoes()) {
            porStatus.merge(s.getStatus(), 1, Integer::sum);
            if (s.getStatus().isEmAberto()
                    && dias(naEtapaDesde(s, encerramento(s)), agora) > DIAS_SEM_MOVIMENTACAO) {
                paradas++;
            }
            if (s.getStatus() == StatusSubmissao.EM_ANALISE) {
                assinaturasPendentes += (int) comissoes.getOrDefault(s.getId(), List.of()).stream()
                        .filter(a -> !a.isResolvida()).count();
            }
        }

        List<PainelRelatorios.Etapa> etapas = Arrays.stream(StatusSubmissao.values())
                .map(s -> new PainelRelatorios.Etapa(s.name(), s.getDescricao(),
                        porStatus.getOrDefault(s, 0), s.isEmAberto()))
                .toList();

        return new PainelRelatorios(
                base.discentes().size(), completos, comBarema, cumpridos, semAtividades,
                etapas, assinaturasPendentes, paradas, DIAS_SEM_MOVIMENTACAO,
                porBarema.values().stream().map(AcumuladorBarema::linha).toList());
    }

    // ════════════════════════════════════════════════════════════════════
    // Discentes
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public RelatorioDiscentes discentes(FiltroRelatorio f) {
        Base base = carregarBase();
        String termo = semAcento(f.termo());
        String situacao = f.situacaoEscolhida();

        List<RelatorioDiscentes.Linha> linhas = new ArrayList<>();
        for (Discente d : base.discentes()) {
            if (!correspondeAoDiscente(d, f, termo)) continue;

            Submissao s = base.submissaoDe(d);
            if (!correspondeASituacao(s, situacao)) continue;

            Situacao sit = apurar(d, base);
            boolean cumprido = sit.baremaCumprido(d);
            if (!correspondeAIntegralizacao(d, sit, cumprido, f.getIntegralizacao())) continue;

            linhas.add(linhaDiscente(d, sit, cumprido, s));
        }

        linhas.sort(ordemDiscentes(f.getOrdem()));
        return new RelatorioDiscentes(linhas, resumoDiscentes(linhas));
    }

    private RelatorioDiscentes.Linha linhaDiscente(Discente d, Situacao sit, boolean cumprido, Submissao s) {
        Barema b = d.getBarema();
        boolean temBarema = b != null;
        return new RelatorioDiscentes.Linha(
                d.getId(),
                d.getNome(),
                d.getEmail(),
                d.getMatricula(),
                TurmaIngresso.de(d),
                temBarema ? b.getId() : null,
                temBarema ? b.getNome() : null,
                d.isCadastroCompleto(),
                sit.atividades(),
                sit.aprovadas(),
                sit.pendentes() + sit.devolvidas(),
                sit.rejeitadas(),
                temBarema ? sit.apuracaoRegistradas().horas() : 0,
                temBarema ? sit.apuracaoAprovadas().horas() : 0,
                temBarema ? sit.apuracaoAprovadas().horasExigidas() : 0,
                temBarema ? sit.apuracaoAprovadas().categorias() : 0,
                temBarema ? sit.apuracaoAprovadas().minimoCategorias() : 0,
                cumprido,
                s != null ? s.getId() : null,
                s != null ? s.getStatus().name() : FiltroRelatorio.SEM,
                s != null ? s.getStatus().getDescricao() : "Sem submissão",
                s != null ? s.getCriadoEm() : null,
                codigo(s));
    }

    private static Comparator<RelatorioDiscentes.Linha> ordemDiscentes(String ordem) {
        Comparator<RelatorioDiscentes.Linha> porNome =
                Comparator.comparing(RelatorioDiscentes.Linha::nome, collator());
        return switch (ordem == null ? "" : ordem) {
            case "progresso" -> Comparator
                    .comparingInt(RelatorioDiscentes.Linha::getPercentualAprovado)
                    .thenComparing(porNome);
            case "horas" -> Comparator
                    .comparingInt(RelatorioDiscentes.Linha::horasAprovadas).reversed()
                    .thenComparing(porNome);
            case "turma" -> Comparator
                    .comparing(RelatorioDiscentes.Linha::turma, TurmaIngresso.MAIS_RECENTE_PRIMEIRO)
                    .thenComparing(porNome);
            default -> porNome;
        };
    }

    private static RelatorioDiscentes.Resumo resumoDiscentes(List<RelatorioDiscentes.Linha> linhas) {
        int comBarema = 0, comSubmissao = 0, cumpridos = 0, semAtividades = 0;
        long horas = 0;
        for (RelatorioDiscentes.Linha l : linhas) {
            if (l.isTemBarema()) {
                comBarema++;
                horas += l.horasAprovadas();
            }
            if (l.isTemSubmissao()) comSubmissao++;
            if (l.baremaCumprido()) cumpridos++;
            if (l.atividades() == 0) semAtividades++;
        }
        return new RelatorioDiscentes.Resumo(linhas.size(), comBarema, comSubmissao,
                cumpridos, semAtividades, Percentual.media(horas, comBarema));
    }

    // ════════════════════════════════════════════════════════════════════
    // Detalhamento individual
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public DetalheDiscente discente(UUID discenteId) {
        Discente d = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", discenteId.toString()));
        Barema barema = d.getBarema();

        List<RegistroAtividade> registros = registroRepository.buscarDoDiscente(discenteId);
        List<BaremaCategoria> categorias = barema == null ? List.of() : apurador.categoriasDo(barema);
        Situacao sit = apurar(barema, categorias, registros);

        Map<String, ParecerResponse.Categoria> aprovadas = porNome(sit.apuracaoAprovadas().detalhe());
        Map<String, ParecerResponse.Categoria> registradas = porNome(sit.apuracaoRegistradas().detalhe());

        // [total, aprovadas, pendentes ou devolvidas, rejeitadas] por categoria
        Map<UUID, int[]> contagem = new HashMap<>();
        for (RegistroAtividade r : registros) {
            UUID cat = ApuradorBarema.categoriaDe(r.getTipoAtividade());
            if (cat == null) continue;
            int[] c = contagem.computeIfAbsent(cat, k -> new int[4]);
            c[0]++;
            switch (r.getStatus()) {
                case APROVADA -> c[1]++;
                case REJEITADA -> c[3]++;
                default -> c[2]++;
            }
        }

        List<DetalheDiscente.Categoria> porCategoria = new ArrayList<>();
        for (BaremaCategoria bc : categorias) {
            String nome = bc.getCategoria().getNome();
            ParecerResponse.Categoria ap = aprovadas.get(nome);
            ParecerResponse.Categoria rg = registradas.get(nome);
            int[] c = contagem.getOrDefault(bc.getCategoria().getId(), new int[4]);
            porCategoria.add(new DetalheDiscente.Categoria(
                    nome, teto(bc),
                    ap == null ? 0 : ap.horasComputadas(),
                    ap == null ? 0 : ap.horasAproveitadas(),
                    rg == null ? 0 : rg.horasAproveitadas(),
                    c[0], c[1], c[2], c[3]));
        }

        List<DetalheDiscente.Atividade> atividades = registros.stream()
                .sorted(Comparator.comparing(RegistroAtividade::getDataInicio).reversed())
                .map(RelatorioServiceImpl::atividade)
                .toList();

        List<DetalheDiscente.Submissao> submissoes = submissaoRepository
                .findByDiscenteIdOrderByCriadoEmDesc(discenteId).stream()
                .map(s -> submissaoDoDetalhe(s, analiseRepository.listarDaSubmissao(s.getId())))
                .toList();

        List<String> pendencias = barema == null
                ? List.of("O discente não possui barema vinculado.")
                : sit.apuracaoAprovadas().pendencias();

        return new DetalheDiscente(
                d.getId(), d.getNome(), d.getEmail(), d.getMatricula(), d.getTelefone(),
                TurmaIngresso.de(d), d.getDataMatricula(), d.isCadastroCompleto(),
                barema != null ? barema.getNome() : null,
                sit.apuracaoAprovadas().horasExigidas(),
                sit.apuracaoAprovadas().minimoCategorias(),
                sit.apuracaoAprovadas().horas(),
                sit.apuracaoRegistradas().horas(),
                sit.apuracaoAprovadas().categorias(),
                sit.apuracaoRegistradas().categorias(),
                sit.baremaCumprido(d),
                pendencias,
                sit.aprovadas(), sit.pendentes(), sit.devolvidas(), sit.rejeitadas(),
                porCategoria, atividades, submissoes);
    }

    private static DetalheDiscente.Atividade atividade(RegistroAtividade r) {
        TipoAtividade tipo = r.getTipoAtividade();
        int rejeitados = (int) r.getComprovantes().stream().filter(Comprovante::isRejeitado).count();
        return new DetalheDiscente.Atividade(
                r.getDataInicio(),
                r.getDataFim(),
                tipo.getBreadcrumb(),
                tipo.getDescricao(),
                r.getDescricao(),
                r.getQuantidadeUtilizacoes() == null ? 1 : r.getQuantidadeUtilizacoes(),
                r.getValorComputado() == null ? 0 : r.getValorComputado(),
                r.getStatus().name(),
                r.getStatus().getDescricao(),
                nome(r.getAvaliadoPor()),
                r.getAvaliadoEm(),
                r.getObservacaoAvaliador(),
                nome(r.getCorrigidoPor()),
                r.getComprovantes().size(),
                rejeitados);
    }

    private DetalheDiscente.Submissao submissaoDoDetalhe(Submissao s, List<AnaliseAvaliador> comissao) {
        Encerramento enc = encerramento(s);
        return new DetalheDiscente.Submissao(
                s.getId(),
                s.getStatus().name(),
                s.getStatus().getDescricao(),
                s.getCriadoEm(),
                nz(s.getHorasNoEnvio()),
                nz(s.getTotalAtividades()),
                nome(s.getPreAnalisePor()),
                s.getPreAnaliseEm(),
                nome(s.getConferenciaPor()),
                s.getConferenciaEm(),
                membros(comissao),
                enc.por(),
                enc.em(),
                codigo(s),
                s.getParecerEmitidoEm());
    }

    // ════════════════════════════════════════════════════════════════════
    // Submissões
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public RelatorioSubmissoes submissoes(FiltroRelatorio f) {
        List<Submissao> todas = submissaoRepository.listarParaAnalise(null);
        Map<UUID, List<AnaliseAvaliador>> comissoes = comissoesPorSubmissao();
        LocalDateTime agora = LocalDateTime.now();

        String termo = semAcento(f.termo());
        String situacao = f.situacaoEscolhida();
        UUID usuarioId = f.usuarioId();
        FiltroRelatorio.Papel papel = f.papelEscolhido();
        boolean porEncerramento = f.referenciaEscolhida() == FiltroRelatorio.Referencia.ENCERRAMENTO;

        List<RelatorioSubmissoes.Linha> linhas = new ArrayList<>();
        for (Submissao s : todas) {
            if (!correspondeAoDiscente(s.getDiscente(), f, termo)) continue;
            if (situacao != null && !FiltroRelatorio.SEM.equals(situacao)
                    && !correspondeASituacao(s, situacao)) continue;

            Encerramento enc = encerramento(s);
            if (!f.noPeriodo(porEncerramento ? enc.em() : s.getCriadoEm())) continue;

            List<AnaliseAvaliador> comissao = comissoes.getOrDefault(s.getId(), List.of());
            if (usuarioId != null && !atuou(usuarioId, papel, s, comissao, enc)) continue;

            linhas.add(linhaSubmissao(s, comissao, enc, agora));
        }

        linhas.sort(ordemSubmissoes(f.getOrdem()));
        return new RelatorioSubmissoes(linhas, resumoSubmissoes(linhas));
    }

    /** O usuário atuou na submissão no papel pedido. */
    private static boolean atuou(UUID usuarioId, FiltroRelatorio.Papel papel, Submissao s,
                                 List<AnaliseAvaliador> comissao, Encerramento enc) {
        boolean preAnalise = mesmo(usuarioId, s.getPreAnalisePor());
        boolean conferencia = mesmo(usuarioId, s.getConferenciaPor());
        boolean membro = comissao.stream()
                .anyMatch(a -> usuarioId.equals(a.getAvaliador().getId()));
        boolean pendente = s.getStatus() == StatusSubmissao.EM_ANALISE && comissao.stream()
                .anyMatch(a -> usuarioId.equals(a.getAvaliador().getId()) && !a.isResolvida());
        boolean encerrou = !enc.naConferencia() && usuarioId.equals(enc.porId());

        return switch (papel) {
            case PRE_ANALISE -> preAnalise;
            case CONFERENCIA -> conferencia;
            case COMISSAO -> membro;
            case COMISSAO_PENDENTE -> pendente;
            case ENCERRAMENTO -> encerrou;
            case QUALQUER -> preAnalise || conferencia || membro || encerrou;
        };
    }

    private RelatorioSubmissoes.Linha linhaSubmissao(Submissao s, List<AnaliseAvaliador> comissao,
                                                     Encerramento enc, LocalDateTime agora) {
        Discente d = s.getDiscente();
        LocalDateTime desde = naEtapaDesde(s, enc);
        LocalDateTime fim = enc.em() != null ? enc.em() : agora;
        long diasNaEtapa = s.getStatus().isEmAberto() ? dias(desde, agora) : 0;
        return new RelatorioSubmissoes.Linha(
                s.getId(),
                d.getId(),
                d.getNome(),
                d.getMatricula(),
                TurmaIngresso.de(d),
                d.getBarema() != null ? d.getBarema().getNome() : null,
                s.getStatus().name(),
                s.getStatus().getDescricao(),
                s.getStatus().isEmAberto(),
                s.getCriadoEm(),
                nz(s.getHorasNoEnvio()),
                nz(s.getCategoriasNoEnvio()),
                nz(s.getTotalAtividades()),
                nome(s.getPreAnalisePor()),
                s.getPreAnaliseEm(),
                nome(s.getConferenciaPor()),
                s.getConferenciaEm(),
                membros(comissao),
                enc.por(),
                enc.em(),
                enc.naConferencia(),
                codigo(s),
                dias(s.getCriadoEm(), fim),
                desde,
                diasNaEtapa,
                diasNaEtapa > DIAS_SEM_MOVIMENTACAO);
    }

    private static Comparator<RelatorioSubmissoes.Linha> ordemSubmissoes(String ordem) {
        Comparator<RelatorioSubmissoes.Linha> recentes = Comparator.comparing(
                RelatorioSubmissoes.Linha::enviadaEm,
                Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()));
        return switch (ordem == null ? "" : ordem) {
            case "antigas" -> Comparator.comparing(RelatorioSubmissoes.Linha::enviadaEm,
                    Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()));
            case "parada" -> Comparator
                    .comparing(RelatorioSubmissoes.Linha::emAberto).reversed()
                    .thenComparing(Comparator.comparingLong(RelatorioSubmissoes.Linha::diasNaEtapa).reversed())
                    .thenComparing(recentes);
            case "discente" -> Comparator.comparing(RelatorioSubmissoes.Linha::discenteNome, collator());
            default -> recentes;
        };
    }

    private static RelatorioSubmissoes.Resumo resumoSubmissoes(List<RelatorioSubmissoes.Linha> linhas) {
        Map<StatusSubmissao, Integer> porStatus = new EnumMap<>(StatusSubmissao.class);
        long diasConclusao = 0;
        int concluidas = 0, assinaturasPendentes = 0;
        for (RelatorioSubmissoes.Linha l : linhas) {
            StatusSubmissao status = StatusSubmissao.valueOf(l.status());
            porStatus.merge(status, 1, Integer::sum);
            if (status == StatusSubmissao.CONCLUIDA) {
                diasConclusao += l.diasTramitacao();
                concluidas++;
            }
            if (status == StatusSubmissao.EM_ANALISE) {
                assinaturasPendentes += l.getComissaoPendentes().size();
            }
        }
        return new RelatorioSubmissoes.Resumo(
                linhas.size(),
                porStatus.getOrDefault(StatusSubmissao.PRE_ANALISE, 0),
                porStatus.getOrDefault(StatusSubmissao.EM_CONFERENCIA, 0),
                porStatus.getOrDefault(StatusSubmissao.EM_ANALISE, 0),
                porStatus.getOrDefault(StatusSubmissao.DEVOLVIDA, 0),
                porStatus.getOrDefault(StatusSubmissao.CONCLUIDA, 0),
                Percentual.media(diasConclusao, concluidas),
                concluidas,
                assinaturasPendentes);
    }

    // ════════════════════════════════════════════════════════════════════
    // Categorias
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public RelatorioCategorias categorias(FiltroRelatorio f) {
        Base base = carregarBase();
        Barema barema = baremaDoRelatorio(f, base);
        if (barema == null) {
            return new RelatorioCategorias(null, null, 0, 0, 0, List.of(), RelatorioCategorias.Tipos.vazio());
        }

        List<BaremaCategoria> categorias = new ArrayList<>(base.categoriasDe(barema));
        categorias.sort(Comparator.comparingInt(bc ->
                bc.getOrdemExibicao() == null ? Integer.MAX_VALUE : bc.getOrdemExibicao()));
        int minimo = barema.getMinimoCategorias() == null ? 0 : barema.getMinimoCategorias();
        String turma = f.turmaEscolhida();

        List<Discente> recorte = base.discentes().stream()
                .filter(d -> d.getBarema() != null && d.getBarema().getId().equals(barema.getId()))
                .filter(d -> turma == null || turma.equals(TurmaIngresso.de(d)))
                .toList();

        Map<UUID, AcumuladorCategoria> acumulado = new LinkedHashMap<>();
        for (BaremaCategoria bc : categorias) {
            acumulado.put(bc.getCategoria().getId(), new AcumuladorCategoria(bc));
        }

        // Um acumulador por tipo vinculado ao barema, na ordem do barema;
        // tipos que saíram do barema mas ainda têm registros entram depois
        Map<UUID, AcumuladorTipo> porTipo = new LinkedHashMap<>();
        List<BaremaTipoAtividade> vinculos = new ArrayList<>(relatorioRepository.tiposDoBarema(barema.getId()));
        vinculos.sort(Comparator.comparingInt((BaremaTipoAtividade v) -> ordemDaCategoria(acumulado,
                        ApuradorBarema.categoriaDe(v.getTipoAtividade())))
                .thenComparingInt(v -> v.getOrdemExibicao() == null ? Integer.MAX_VALUE : v.getOrdemExibicao()));
        for (BaremaTipoAtividade v : vinculos) {
            porTipo.put(v.getTipoAtividade().getId(), new AcumuladorTipo(v.getTipoAtividade(), v));
        }

        int comMinimo = 0;
        for (Discente d : recorte) {
            List<RegistroAtividade> registros = base.registrosDe(d);
            ApuradorBarema.Resultado aprovadas = apurador.apurar(barema, categorias, registros,
                    r -> r.getStatus() == StatusRegistro.APROVADA, "Nenhuma atividade foi aprovada.");
            if (aprovadas.categorias() >= minimo && aprovadas.totalAtividades() > 0) comMinimo++;

            Map<UUID, Integer> usosDoDiscente = new HashMap<>();
            for (RegistroAtividade r : registros) {
                AcumuladorCategoria acc = acumulado.get(ApuradorBarema.categoriaDe(r.getTipoAtividade()));
                if (acc != null) acc.contarAtividade(r.getStatus());

                AcumuladorTipo tipo = porTipo.computeIfAbsent(r.getTipoAtividade().getId(),
                        id -> new AcumuladorTipo(r.getTipoAtividade(), null));
                tipo.contarRegistro(r);
                if (r.getStatus().contaParaLimite()) {
                    usosDoDiscente.merge(tipo.id, quantidade(r), Integer::sum);
                }
            }
            // Discentes distintos por tipo e quem já esgotou as utilizações
            for (Map.Entry<UUID, Integer> uso : usosDoDiscente.entrySet()) {
                porTipo.get(uso.getKey()).contarDiscente(uso.getValue());
            }
            registros.stream().map(r -> r.getTipoAtividade().getId()).distinct()
                    .filter(id -> !usosDoDiscente.containsKey(id))
                    .forEach(id -> porTipo.get(id).contarDiscente(0));

            Map<String, ParecerResponse.Categoria> porNome = porNome(aprovadas.detalhe());
            for (AcumuladorCategoria acc : acumulado.values()) {
                acc.contarDiscente(porNome.get(acc.nome));
            }
        }

        // ── Tipos: posições pelo número de registros ────────────────────
        Map<UUID, Integer> registrosPorCategoria = new HashMap<>();
        for (AcumuladorTipo t : porTipo.values()) {
            if (t.categoriaId != null) registrosPorCategoria.merge(t.categoriaId, t.registros, Integer::sum);
        }
        Map<UUID, Integer> posicaoGeral = posicoes(porTipo.values().stream().toList());
        Map<UUID, Integer> posicaoNaCategoria = new HashMap<>();
        porTipo.values().stream()
                .collect(Collectors.groupingBy(t -> t.categoriaId == null ? SEM_CATEGORIA : t.categoriaId))
                .values()
                .forEach(grupo -> posicaoNaCategoria.putAll(posicoes(grupo)));

        List<RelatorioCategorias.LinhaTipo> todosOsTipos = porTipo.values().stream()
                .map(t -> t.linha(ordemDaCategoria(acumulado, t.categoriaId),
                        registrosPorCategoria.getOrDefault(t.categoriaId, 0),
                        posicaoGeral.get(t.id), posicaoNaCategoria.get(t.id)))
                .toList();

        // ── Categorias ──────────────────────────────────────────────────
        int discentes = recorte.size();
        List<RelatorioCategorias.Linha> linhas = acumulado.values().stream()
                .map(acc -> {
                    List<RelatorioCategorias.LinhaTipo> daCategoria = todosOsTipos.stream()
                            .filter(t -> acc.id.equals(t.categoriaId()))
                            .toList();
                    return acc.linha(discentes, daCategoria);
                })
                .toList();

        // Destaca a(s) categoria(s) de menor índice, quando há a quem comparar
        int menor = linhas.stream().mapToInt(RelatorioCategorias.Linha::getIndice).min().orElse(100);
        boolean destacar = discentes > 0 && linhas.size() > 1 && menor < 100;
        List<RelatorioCategorias.Linha> marcadas = new ArrayList<>(linhas.stream()
                .map(l -> destacar && l.getIndice() == menor ? l.comDestaque() : l)
                .toList());

        if (!"barema".equals(f.getOrdem())) {
            marcadas.sort(Comparator.comparingInt(RelatorioCategorias.Linha::getIndice)
                    .thenComparingInt(RelatorioCategorias.Linha::ordem));
        }

        return new RelatorioCategorias(barema.getId(), barema.getNome(), discentes,
                minimo, comMinimo, marcadas, tipos(f, todosOsTipos, acumulado));
    }

    private static final UUID SEM_CATEGORIA = new UUID(0, 0);

    /** O recorte do ranking de tipos: filtros de categoria e uso, e a ordenação. */
    private static RelatorioCategorias.Tipos tipos(FiltroRelatorio f,
                                                   List<RelatorioCategorias.LinhaTipo> todos,
                                                   Map<UUID, AcumuladorCategoria> categorias) {
        int noBarema = (int) todos.stream().filter(RelatorioCategorias.LinhaTipo::noBarema).count();
        int usados = (int) todos.stream().filter(t -> t.noBarema() && !t.isSemUso()).count();
        int registros = todos.stream().mapToInt(RelatorioCategorias.LinhaTipo::registros).sum();
        // Mesmo desempate do ranking: mais registros, depois mais discentes
        RelatorioCategorias.LinhaTipo maisUsado = todos.stream()
                .filter(t -> !t.isSemUso())
                .min(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::posicaoGeral)
                        .thenComparing(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::discentes).reversed())
                        .thenComparingInt(RelatorioCategorias.LinhaTipo::categoriaOrdem)
                        .thenComparingInt(RelatorioCategorias.LinhaTipo::ordemNoBarema))
                .orElse(null);
        int empatados = maisUsado == null ? 0 : (int) todos.stream()
                .filter(t -> t != maisUsado && !t.isSemUso() && t.registros() == maisUsado.registros())
                .count();

        UUID categoria = f.categoriaId();
        AcumuladorCategoria escolhida = categoria == null ? null : categorias.get(categoria);
        String uso = f.usoEscolhido();

        List<RelatorioCategorias.LinhaTipo> filtrados = new ArrayList<>(todos.stream()
                .filter(t -> escolhida == null || escolhida.id.equals(t.categoriaId()))
                .filter(t -> uso == null || ("COM".equals(uso) ? !t.isSemUso() : t.isSemUso()))
                .toList());

        Comparator<RelatorioCategorias.LinhaTipo> ordemDoBarema =
                Comparator.comparingInt(RelatorioCategorias.LinhaTipo::categoriaOrdem)
                        .thenComparing(t -> !t.noBarema())
                        .thenComparingInt(RelatorioCategorias.LinhaTipo::ordemNoBarema);
        Comparator<RelatorioCategorias.LinhaTipo> criterio = switch (f.ordemTiposEscolhida()) {
            case "discentes" -> Comparator.comparingInt(RelatorioCategorias.LinhaTipo::discentes).reversed()
                    .thenComparing(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::registros).reversed());
            case "horas" -> Comparator.comparingInt(RelatorioCategorias.LinhaTipo::horasAprovadas).reversed()
                    .thenComparing(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::registros).reversed());
            case "barema" -> ordemDoBarema;
            default -> Comparator.comparingInt(RelatorioCategorias.LinhaTipo::registros).reversed()
                    .thenComparing(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::discentes).reversed());
        };
        filtrados.sort(criterio.thenComparing(ordemDoBarema));

        return new RelatorioCategorias.Tipos(filtrados, noBarema, usados, registros,
                escolhida == null ? null : escolhida.nome, maisUsado, empatados);
    }

    /**
     * Posição de cada tipo pelo número de registros, em competição: empates
     * dividem a posição e a seguinte salta (1, 2, 2, 4). Tipos sem uso ficam
     * sem posição (zero).
     */
    private static Map<UUID, Integer> posicoes(List<AcumuladorTipo> tipos) {
        List<AcumuladorTipo> ordenados = new ArrayList<>(tipos);
        ordenados.sort(Comparator.comparingInt((AcumuladorTipo t) -> t.registros).reversed());
        Map<UUID, Integer> posicoes = new HashMap<>();
        int posicao = 0, anterior = -1;
        for (int i = 0; i < ordenados.size(); i++) {
            AcumuladorTipo t = ordenados.get(i);
            if (t.registros != anterior) {
                posicao = i + 1;
                anterior = t.registros;
            }
            posicoes.put(t.id, t.registros == 0 ? 0 : posicao);
        }
        return posicoes;
    }

    private static int ordemDaCategoria(Map<UUID, AcumuladorCategoria> categorias, UUID categoriaId) {
        AcumuladorCategoria acc = categoriaId == null ? null : categorias.get(categoriaId);
        return acc == null ? Integer.MAX_VALUE : acc.ordem;
    }

    private static int quantidade(RegistroAtividade r) {
        Integer q = r.getQuantidadeUtilizacoes();
        return q == null || q < 1 ? 1 : q;
    }

    /** O barema escolhido; sem escolha, o que tem mais discentes vinculados. */
    private Barema baremaDoRelatorio(FiltroRelatorio f, Base base) {
        List<Barema> baremas = baremaRepository.findAllByOrderByAnoPpcDesc();
        if (baremas.isEmpty()) return null;

        UUID escolhido = f.baremaId();
        if (escolhido != null) {
            for (Barema b : baremas) {
                if (b.getId().equals(escolhido)) return b;
            }
        }

        Map<UUID, Long> vinculados = base.discentes().stream()
                .filter(d -> d.getBarema() != null)
                .collect(Collectors.groupingBy(d -> d.getBarema().getId(), Collectors.counting()));
        return baremas.stream()
                .max(Comparator.comparingLong(b -> vinculados.getOrDefault(b.getId(), 0L)))
                .orElse(baremas.get(0));
    }

    // ════════════════════════════════════════════════════════════════════
    // Turmas
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public RelatorioTurmas turmas(FiltroRelatorio f) {
        Base base = carregarBase();
        UUID baremaId = f.baremaId();

        Map<String, AcumuladorTurma> porTurma = new TreeMap<>(TurmaIngresso.MAIS_RECENTE_PRIMEIRO);
        AcumuladorTurma total = new AcumuladorTurma();

        for (Discente d : base.discentes()) {
            if (f.baremaVazio() && d.getBarema() != null) continue;
            if (baremaId != null && (d.getBarema() == null || !d.getBarema().getId().equals(baremaId))) continue;

            Situacao sit = apurar(d, base);
            Submissao s = base.submissaoDe(d);
            porTurma.computeIfAbsent(TurmaIngresso.de(d), k -> new AcumuladorTurma()).somar(d, sit, s);
            total.somar(d, sit, s);
        }

        List<RelatorioTurmas.Linha> linhas = porTurma.entrySet().stream()
                .map(e -> e.getValue().linha(e.getKey()))
                .toList();
        return new RelatorioTurmas(linhas, total.linha(null));
    }

    // ════════════════════════════════════════════════════════════════════
    // Equipe
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public RelatorioEquipe equipe(FiltroRelatorio f) {
        LocalDateTime de = f.inicioConsulta();
        LocalDateTime ate = f.fimConsulta();

        Map<UUID, Map<StatusComprovante, Integer>> comprovantes =
                porUsuarioEStatus(relatorioRepository.decisoesSobreComprovantes(de, ate));
        Map<UUID, Map<StatusRegistro, Integer>> atividades =
                porUsuarioEStatus(relatorioRepository.decisoesSobreAtividades(de, ate));
        Map<UUID, Integer> correcoes = relatorioRepository.correcoes(de, ate);
        Map<UUID, Integer> preAnalises = relatorioRepository.preAnalises(de, ate);
        Map<UUID, Integer> conferencias = relatorioRepository.conferencias(de, ate);
        Map<UUID, Integer> encerramentos = relatorioRepository.encerramentos(de, ate);
        Map<UUID, Integer> concluidas = relatorioRepository.analisesConcluidas(de, ate);
        Map<UUID, Integer> dispensas = relatorioRepository.dispensas(de, ate);
        Map<UUID, Integer> pendentes = relatorioRepository.analisesPendentes();

        PerfilUsuario perfil = f.perfilEscolhido();
        List<RelatorioEquipe.Linha> linhas = new ArrayList<>();
        for (Usuario u : usuarioRepository.findAll()) {
            if (u.getPerfil() == PerfilUsuario.SUPER_ADMIN) continue;
            if (perfil != null && u.getPerfil() != perfil) continue;

            UUID id = u.getId();
            Map<StatusComprovante, Integer> comp = comprovantes.getOrDefault(id, Map.of());
            Map<StatusRegistro, Integer> ativ = atividades.getOrDefault(id, Map.of());
            linhas.add(new RelatorioEquipe.Linha(
                    id, u.getNome(), u.getPerfil().name(),
                    UsuarioListaResponse.descricaoDe(u.getPerfil()),
                    preAnalises.getOrDefault(id, 0),
                    comp.getOrDefault(StatusComprovante.CONFERIDO, 0),
                    comp.getOrDefault(StatusComprovante.EM_CONFERENCIA, 0),
                    comp.getOrDefault(StatusComprovante.REJEITADO, 0),
                    conferencias.getOrDefault(id, 0),
                    ativ.getOrDefault(StatusRegistro.APROVADA, 0),
                    ativ.getOrDefault(StatusRegistro.REJEITADA, 0),
                    ativ.getOrDefault(StatusRegistro.DEVOLVIDA, 0),
                    correcoes.getOrDefault(id, 0),
                    concluidas.getOrDefault(id, 0),
                    pendentes.getOrDefault(id, 0),
                    dispensas.getOrDefault(id, 0),
                    encerramentos.getOrDefault(id, 0)));
        }

        Comparator<RelatorioEquipe.Linha> porNome =
                Comparator.comparing(RelatorioEquipe.Linha::nome, collator());
        linhas.sort("acoes".equals(f.getOrdem())
                ? Comparator.comparingInt(RelatorioEquipe.Linha::getTotalAcoes).reversed().thenComparing(porNome)
                : porNome);

        return new RelatorioEquipe(linhas, totalEquipe(linhas));
    }

    private static RelatorioEquipe.Linha totalEquipe(List<RelatorioEquipe.Linha> linhas) {
        int[] t = new int[13];
        for (RelatorioEquipe.Linha l : linhas) {
            t[0] += l.preAnalises();
            t[1] += l.comprovantesConferidos();
            t[2] += l.comprovantesEncaminhados();
            t[3] += l.comprovantesRejeitados();
            t[4] += l.conferencias();
            t[5] += l.atividadesAprovadas();
            t[6] += l.atividadesRejeitadas();
            t[7] += l.atividadesDevolvidas();
            t[8] += l.correcoes();
            t[9] += l.analisesConcluidas();
            t[10] += l.analisesPendentes();
            t[11] += l.dispensas();
            t[12] += l.encerramentos();
        }
        return new RelatorioEquipe.Linha(null, "Total", null, null,
                t[0], t[1], t[2], t[3], t[4], t[5], t[6], t[7], t[8], t[9], t[10], t[11], t[12]);
    }

    // ════════════════════════════════════════════════════════════════════
    // Filtros: opções e descrição
    // ════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public OpcoesRelatorio opcoes() {
        List<Opcao> baremas = baremaRepository.findAllByOrderByAnoPpcDesc().stream()
                .map(b -> new Opcao(b.getId().toString(), b.getNome()))
                .toList();

        List<Opcao> turmas = relatorioRepository.discentes().stream()
                .map(TurmaIngresso::de)
                .distinct()
                .sorted(TurmaIngresso.MAIS_RECENTE_PRIMEIRO)
                .map(t -> new Opcao(t, FiltroRelatorio.rotuloTurma(t)))
                .toList();

        List<Opcao> usuarios = usuarioRepository.findAll().stream()
                .filter(u -> u.getPerfil() != PerfilUsuario.SUPER_ADMIN)
                .sorted(Comparator.comparing(Usuario::getNome, collator()))
                .map(u -> new Opcao(u.getId().toString(),
                        u.getNome() + " (" + UsuarioListaResponse.descricaoDe(u.getPerfil()) + ")"))
                .toList();

        List<Opcao> situacoes = new ArrayList<>();
        situacoes.add(new Opcao(FiltroRelatorio.EM_ABERTO, "Em andamento (qualquer etapa)"));
        for (StatusSubmissao s : StatusSubmissao.values()) {
            situacoes.add(new Opcao(s.name(), s.getDescricao()));
        }

        List<Opcao> papeis = Arrays.stream(FiltroRelatorio.Papel.values())
                .map(p -> new Opcao(p.name(), p.getDescricao()))
                .toList();

        List<Opcao> perfis = List.of(
                new Opcao(PerfilUsuario.COORDENADOR.name(), "Coordenador"),
                new Opcao(PerfilUsuario.AVALIADOR.name(), "Avaliador"),
                new Opcao(PerfilUsuario.CONFERENTE.name(), "Conferente"));

        return new OpcoesRelatorio(baremas, turmas, usuarios, situacoes, papeis, perfis);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> descreverFiltros(FiltroRelatorio f) {
        List<String> descricao = new ArrayList<>();

        if (!f.termo().isEmpty()) {
            descricao.add("Busca: “" + f.getQ().trim() + "”");
        }
        if (f.baremaVazio()) {
            descricao.add("Barema: sem barema vinculado");
        } else if (f.baremaId() != null) {
            baremaRepository.findById(f.baremaId())
                    .ifPresent(b -> descricao.add("Barema: " + b.getNome()));
        }
        if (f.turmaEscolhida() != null) {
            descricao.add("Turma de ingresso: " + FiltroRelatorio.rotuloTurma(f.turmaEscolhida()));
        }

        String situacao = f.situacaoEscolhida();
        if (situacao != null) {
            String rotulo = switch (situacao) {
                case FiltroRelatorio.SEM -> "sem submissão";
                case FiltroRelatorio.EM_ABERTO -> "em andamento";
                default -> StatusSubmissao.valueOf(situacao).getDescricao().toLowerCase(PT_BR);
            };
            descricao.add("Situação da submissão: " + rotulo);
        }

        String integralizacao = f.getIntegralizacao() == null ? "" : f.getIntegralizacao().trim();
        switch (integralizacao) {
            case "CUMPRIDO" -> descricao.add("Barema: cumprido com as atividades aprovadas");
            case "PENDENTE" -> descricao.add("Barema: ainda não cumprido");
            case "SEM_ATIVIDADES" -> descricao.add("Sem atividades registradas");
            default -> { }
        }

        String cadastro = f.getCadastro() == null ? "" : f.getCadastro().trim();
        switch (cadastro) {
            case "COMPLETO" -> descricao.add("Cadastro: completo");
            case "PENDENTE" -> descricao.add("Cadastro: pré-cadastrado");
            default -> { }
        }

        if (f.usuarioId() != null) {
            usuarioRepository.findById(f.usuarioId()).ifPresent(u -> descricao.add(
                    "Usuário: " + u.getNome() + " — " + f.papelEscolhido().getDescricao().toLowerCase(PT_BR)));
        }

        if (f.temPeriodo()) {
            String referencia = (f.getReferencia() == null || f.getReferencia().isBlank())
                    ? "" : " (" + f.referenciaEscolhida().getDescricao().toLowerCase(PT_BR) + ")";
            descricao.add("Período" + referencia + ": " + periodo(f));
        }

        PerfilUsuario perfil = f.perfilEscolhido();
        if (perfil != null) {
            descricao.add("Perfil: " + UsuarioListaResponse.descricaoDe(perfil));
        }

        if (f.categoriaId() != null) {
            categoriaRepository.findById(f.categoriaId())
                    .ifPresent(c -> descricao.add("Tipos da categoria: " + c.getNome()));
        }
        String uso = f.usoEscolhido();
        if (uso != null) {
            descricao.add("COM".equals(uso) ? "Tipos: só os usados" : "Tipos: só os nunca usados");
        }
        return descricao;
    }

    private static String periodo(FiltroRelatorio f) {
        var de = f.dataInicial();
        var ate = f.dataFinal();
        if (de != null && ate != null) return de.format(DATA) + " a " + ate.format(DATA);
        if (de != null) return "a partir de " + de.format(DATA);
        return "até " + ate.format(DATA);
    }

    // ════════════════════════════════════════════════════════════════════
    // Base comum e apuração
    // ════════════════════════════════════════════════════════════════════

    /** Tudo o que os relatórios de discentes, turmas, categorias e o painel leem. */
    private record Base(
            List<Discente> discentes,
            Map<UUID, List<RegistroAtividade>> registros,
            Map<UUID, List<BaremaCategoria>> categorias,
            List<Submissao> submissoes,
            Map<UUID, Submissao> ultimaSubmissao
    ) {
        List<RegistroAtividade> registrosDe(Discente d) {
            return registros.getOrDefault(d.getId(), List.of());
        }

        List<BaremaCategoria> categoriasDe(Barema b) {
            return b == null ? List.of() : categorias.getOrDefault(b.getId(), List.of());
        }

        Submissao submissaoDe(Discente d) {
            return ultimaSubmissao.get(d.getId());
        }
    }

    private Base carregarBase() {
        List<Discente> discentes = relatorioRepository.discentes();

        Map<UUID, List<RegistroAtividade>> registros = relatorioRepository.registrosComCategoria()
                .stream()
                .collect(Collectors.groupingBy(r -> r.getDiscente().getId()));

        Map<UUID, List<BaremaCategoria>> categorias = relatorioRepository.categoriasDosBaremas()
                .stream()
                .collect(Collectors.groupingBy(bc -> bc.getId().getBaremaId()));

        // Vêm em ordem de envio: a mais recente de cada discente prevalece
        List<Submissao> submissoes = submissaoRepository.listarParaAnalise(null);
        Map<UUID, Submissao> ultima = new HashMap<>();
        for (Submissao s : submissoes) {
            ultima.put(s.getDiscente().getId(), s);
        }

        return new Base(discentes, registros, categorias, submissoes, ultima);
    }

    /** O discente diante do barema: o aprovado e o registrado, com as contagens. */
    private record Situacao(
            ApuradorBarema.Resultado apuracaoAprovadas,
            ApuradorBarema.Resultado apuracaoRegistradas,
            int atividades,
            int aprovadas,
            int pendentes,
            int devolvidas,
            int rejeitadas
    ) {
        boolean baremaCumprido(Discente d) {
            return d.getBarema() != null && apuracaoAprovadas.requisitosAtendidos();
        }
    }

    private Situacao apurar(Discente d, Base base) {
        return apurar(d.getBarema(), base.categoriasDe(d.getBarema()), base.registrosDe(d));
    }

    /**
     * A mesma regra da análise e do parecer: aprovadas para o que já vale,
     * e tudo que ainda conta para o limite (não rejeitado) para o registrado.
     */
    private Situacao apurar(Barema barema, List<BaremaCategoria> categorias,
                            List<RegistroAtividade> registros) {
        ApuradorBarema.Resultado aprovadas = apurador.apurar(barema, categorias, registros,
                r -> r.getStatus() == StatusRegistro.APROVADA, "Nenhuma atividade foi aprovada.");
        ApuradorBarema.Resultado registradas = apurador.apurar(barema, categorias, registros,
                r -> r.getStatus().contaParaLimite(), "Nenhuma atividade registrada.");

        int qtdAprovadas = 0, qtdPendentes = 0, qtdDevolvidas = 0, qtdRejeitadas = 0;
        for (RegistroAtividade r : registros) {
            switch (r.getStatus()) {
                case APROVADA -> qtdAprovadas++;
                case PENDENTE -> qtdPendentes++;
                case DEVOLVIDA -> qtdDevolvidas++;
                case REJEITADA -> qtdRejeitadas++;
            }
        }
        return new Situacao(aprovadas, registradas, registros.size(),
                qtdAprovadas, qtdPendentes, qtdDevolvidas, qtdRejeitadas);
    }

    // ── Filtros sobre o discente ────────────────────────────────────────

    private static boolean correspondeAoDiscente(Discente d, FiltroRelatorio f, String termo) {
        if (!termo.isEmpty()) {
            String alvo = semAcento((d.getNome() + " " + d.getMatricula() + " "
                    + (d.getEmail() == null ? "" : d.getEmail())).toLowerCase(PT_BR));
            if (!alvo.contains(termo)) return false;
        }

        if (f.baremaVazio()) {
            if (d.getBarema() != null) return false;
        } else if (f.baremaId() != null) {
            if (d.getBarema() == null || !d.getBarema().getId().equals(f.baremaId())) return false;
        }

        String turma = f.turmaEscolhida();
        if (turma != null && !turma.equals(TurmaIngresso.de(d))) return false;

        String cadastro = f.getCadastro() == null ? "" : f.getCadastro().trim();
        if ("COMPLETO".equals(cadastro) && !d.isCadastroCompleto()) return false;
        if ("PENDENTE".equals(cadastro) && d.isCadastroCompleto()) return false;

        return true;
    }

    private static boolean correspondeASituacao(Submissao s, String situacao) {
        if (situacao == null) return true;
        if (FiltroRelatorio.SEM.equals(situacao)) return s == null;
        if (s == null) return false;
        if (FiltroRelatorio.EM_ABERTO.equals(situacao)) return s.getStatus().isEmAberto();
        return s.getStatus().name().equals(situacao);
    }

    private static boolean correspondeAIntegralizacao(Discente d, Situacao sit,
                                                      boolean cumprido, String valor) {
        if (valor == null || valor.isBlank()) return true;
        return switch (valor.trim()) {
            case "CUMPRIDO" -> cumprido;
            case "PENDENTE" -> d.getBarema() != null && !cumprido;
            case "SEM_ATIVIDADES" -> sit.atividades() == 0;
            default -> true;
        };
    }

    // ── Etapas da submissão ─────────────────────────────────────────────

    /** Quem encerrou a submissão e quando, se ela está encerrada. */
    private record Encerramento(UUID porId, String por, LocalDateTime em, boolean naConferencia) {
        static final Encerramento NENHUM = new Encerramento(null, null, null, false);
    }

    /**
     * Uma submissão é encerrada pela avaliação final (concluída ou
     * devolvida) ou, antes dela, pela conferência, quando a rejeição de
     * comprovantes faz o barema deixar de fechar.
     */
    private static Encerramento encerramento(Submissao s) {
        if (!s.getStatus().isEncerrada()) return Encerramento.NENHUM;

        if (s.getAnalisadoEm() != null) {
            Usuario u = s.getAnalisadoPor();
            return new Encerramento(u != null ? u.getId() : null, nome(u), s.getAnalisadoEm(), false);
        }
        if (s.getStatus() == StatusSubmissao.DEVOLVIDA && s.getConferenciaEm() != null) {
            Usuario u = s.getConferenciaPor();
            return new Encerramento(u != null ? u.getId() : null, nome(u), s.getConferenciaEm(), true);
        }
        return new Encerramento(null, null, s.getAtualizadoEm(), false);
    }

    /**
     * Desde quando a submissão está na etapa atual.
     *
     * Na pré-análise vale a última gravação da própria submissão, que é o
     * envio ou o reenvio: as decisões da triagem ficam nos comprovantes.
     */
    private static LocalDateTime naEtapaDesde(Submissao s, Encerramento enc) {
        return switch (s.getStatus()) {
            case PRE_ANALISE -> primeiro(s.getAtualizadoEm(), s.getCriadoEm());
            case EM_CONFERENCIA -> primeiro(s.getPreAnaliseEm(), s.getAtualizadoEm());
            case EM_ANALISE -> primeiro(s.getConferenciaEm(), s.getPreAnaliseEm(), s.getAtualizadoEm());
            case DEVOLVIDA, CONCLUIDA -> primeiro(enc.em(), s.getAtualizadoEm());
        };
    }

    private Map<UUID, List<AnaliseAvaliador>> comissoesPorSubmissao() {
        return relatorioRepository.participacoes().stream()
                .collect(Collectors.groupingBy(a -> a.getSubmissao().getId()));
    }

    private static List<MembroComissao> membros(List<AnaliseAvaliador> comissao) {
        return comissao.stream()
                .map(a -> new MembroComissao(a.getAvaliador().getNome(), a.getConcluidaEm(),
                        a.getDispensadoEm(), a.getMotivoDispensa()))
                .sorted(Comparator.comparing(MembroComissao::nome, collator()))
                .toList();
    }

    // ── Acumuladores ────────────────────────────────────────────────────

    private static final class AcumuladorBarema {
        private final Barema barema;
        private int discentes, semSubmissao, emAberto, devolvidas, concluidas, cumpridos;
        private long horas;

        AcumuladorBarema(Barema barema) {
            this.barema = barema;
        }

        void somar(Situacao sit, boolean cumprido, Submissao s) {
            discentes++;
            horas += sit.apuracaoAprovadas().horas();
            if (cumprido) cumpridos++;
            if (s == null) {
                semSubmissao++;
            } else if (s.getStatus().isEmAberto()) {
                emAberto++;
            } else if (s.getStatus() == StatusSubmissao.DEVOLVIDA) {
                devolvidas++;
            } else if (s.getStatus() == StatusSubmissao.CONCLUIDA) {
                concluidas++;
            }
        }

        PainelRelatorios.LinhaBarema linha() {
            return new PainelRelatorios.LinhaBarema(
                    barema.getId(), barema.getNome(),
                    nz(barema.getHorasTotaisExigidas()), nz(barema.getMinimoCategorias()),
                    discentes, semSubmissao, emAberto, devolvidas, concluidas, cumpridos,
                    Percentual.media(horas, discentes));
        }
    }

    private static final class AcumuladorCategoria {
        private final UUID id;
        private final String nome;
        private final int ordem;
        private final int teto;
        private int discentesComAprovada, discentesNoTeto, atividades, aprovadas, rejeitadas, emAnalise;
        private int horas;

        AcumuladorCategoria(BaremaCategoria bc) {
            this.id = bc.getCategoria().getId();
            this.nome = bc.getCategoria().getNome();
            this.ordem = bc.getOrdemExibicao() == null ? Integer.MAX_VALUE : bc.getOrdemExibicao();
            this.teto = teto(bc);
        }

        void contarAtividade(StatusRegistro status) {
            atividades++;
            switch (status) {
                case APROVADA -> aprovadas++;
                case REJEITADA -> rejeitadas++;
                default -> emAnalise++;
            }
        }

        /** Soma o que um discente aproveitou nesta categoria (nulo: nada aprovado). */
        void contarDiscente(ParecerResponse.Categoria apuracao) {
            if (apuracao == null || apuracao.horasAproveitadas() <= 0) return;
            discentesComAprovada++;
            horas += apuracao.horasAproveitadas();
            if (teto > 0 && apuracao.horasAproveitadas() >= teto) discentesNoTeto++;
        }

        RelatorioCategorias.Linha linha(int discentes, List<RelatorioCategorias.LinhaTipo> tipos) {
            int noBarema = (int) tipos.stream().filter(RelatorioCategorias.LinhaTipo::noBarema).count();
            int usados = (int) tipos.stream().filter(t -> t.noBarema() && !t.isSemUso()).count();
            RelatorioCategorias.LinhaTipo maisUsado = tipos.stream()
                    .filter(t -> !t.isSemUso())
                    .min(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::posicaoNaCategoria)
                            .thenComparing(Comparator.comparingInt(RelatorioCategorias.LinhaTipo::discentes).reversed())
                            .thenComparingInt(RelatorioCategorias.LinhaTipo::ordemNoBarema))
                    .orElse(null);
            return new RelatorioCategorias.Linha(nome, ordem, teto, discentes,
                    discentesComAprovada, discentesNoTeto, atividades, aprovadas,
                    rejeitadas, emAnalise, horas, false, id, noBarema, usados, maisUsado);
        }
    }

    /** Uso de um tipo de atividade no recorte. */
    private static final class AcumuladorTipo {
        private final UUID id;
        private final UUID categoriaId;
        private final String descricao, subcategoria, unidade, categoriaNome;
        private final int ordemNoBarema, valor, maxUtilizacoes;
        private final boolean noBarema;
        private int registros, utilizacoes, discentes, discentesNoLimite,
                aprovadas, rejeitadas, pendentes, horasAprovadas;

        AcumuladorTipo(TipoAtividade tipo, BaremaTipoAtividade vinculo) {
            this.id = tipo.getId();
            this.categoriaId = ApuradorBarema.categoriaDe(tipo);
            this.descricao = tipo.getDescricao();
            this.subcategoria = tipo.getSubcategoria() == null ? null : tipo.getSubcategoria().getNome();
            this.categoriaNome = tipo.getSubcategoria() != null
                    ? tipo.getSubcategoria().getCategoria().getNome()
                    : (tipo.getCategoria() == null ? "Sem categoria" : tipo.getCategoria().getNome());
            this.noBarema = vinculo != null;
            this.unidade = vinculo == null || vinculo.getUnidade() == null ? null : vinculo.getUnidade().getDescricao();
            this.ordemNoBarema = vinculo == null || vinculo.getOrdemExibicao() == null
                    ? Integer.MAX_VALUE : vinculo.getOrdemExibicao();
            this.valor = vinculo == null ? 0 : nz(vinculo.getValorPorRegistro());
            this.maxUtilizacoes = vinculo == null ? 0 : nz(vinculo.getMaxUtilizacoes());
        }

        void contarRegistro(RegistroAtividade r) {
            registros++;
            utilizacoes += quantidade(r);
            switch (r.getStatus()) {
                case APROVADA -> {
                    aprovadas++;
                    horasAprovadas += nz(r.getValorComputado());
                }
                case REJEITADA -> rejeitadas++;
                default -> pendentes++;
            }
        }

        /** Um discente que registrou o tipo, com as utilizações que ainda contam. */
        void contarDiscente(int usosQueContam) {
            discentes++;
            if (maxUtilizacoes > 0 && usosQueContam >= maxUtilizacoes) discentesNoLimite++;
        }

        RelatorioCategorias.LinhaTipo linha(int categoriaOrdem, int registrosDaCategoria,
                                            int posicaoGeral, int posicaoNaCategoria) {
            return new RelatorioCategorias.LinhaTipo(id, descricao, subcategoria, categoriaId,
                    categoriaNome, categoriaOrdem, ordemNoBarema, unidade, valor, maxUtilizacoes, noBarema,
                    registros, utilizacoes, discentes, discentesNoLimite, aprovadas, rejeitadas,
                    pendentes, horasAprovadas, registrosDaCategoria, posicaoGeral, posicaoNaCategoria);
        }
    }

    private static final class AcumuladorTurma {
        private int discentes, comBarema, semAtividades, comSubmissao, emAberto, devolvidas,
                concluidas, cumpridos;
        private long horasAprovadas, horasRegistradas;

        void somar(Discente d, Situacao sit, Submissao s) {
            discentes++;
            if (sit.atividades() == 0) semAtividades++;
            if (d.getBarema() != null) {
                comBarema++;
                horasAprovadas += sit.apuracaoAprovadas().horas();
                horasRegistradas += sit.apuracaoRegistradas().horas();
                if (sit.baremaCumprido(d)) cumpridos++;
            }
            if (s != null) {
                comSubmissao++;
                if (s.getStatus().isEmAberto()) emAberto++;
                else if (s.getStatus() == StatusSubmissao.DEVOLVIDA) devolvidas++;
                else if (s.getStatus() == StatusSubmissao.CONCLUIDA) concluidas++;
            }
        }

        RelatorioTurmas.Linha linha(String turma) {
            return new RelatorioTurmas.Linha(turma, discentes, comBarema, semAtividades,
                    comSubmissao, emAberto, devolvidas, concluidas, cumpridos,
                    horasAprovadas, horasRegistradas);
        }
    }

    // ── Apoio ───────────────────────────────────────────────────────────

    private String codigo(Submissao s) {
        return (s != null && s.getCodigoVerificacao() != null)
                ? geradorCodigo.formatar(s.getCodigoVerificacao()) : null;
    }

    private static <E extends Enum<E>> Map<UUID, Map<E, Integer>> porUsuarioEStatus(List<Object[]> linhas) {
        Map<UUID, Map<E, Integer>> mapa = new HashMap<>();
        for (Object[] l : linhas) {
            @SuppressWarnings("unchecked")
            E status = (E) l[1];
            mapa.computeIfAbsent((UUID) l[0], k -> new HashMap<>())
                    .merge(status, ((Number) l[2]).intValue(), Integer::sum);
        }
        return mapa;
    }

    private static Map<String, ParecerResponse.Categoria> porNome(List<ParecerResponse.Categoria> detalhe) {
        return detalhe.stream().collect(Collectors.toMap(
                ParecerResponse.Categoria::nome, Function.identity(), (a, b) -> a));
    }

    private static int teto(BaremaCategoria bc) {
        return bc.getHorasMaximas() == null ? 0 : bc.getHorasMaximas();
    }

    private static boolean mesmo(UUID id, Usuario u) {
        return u != null && id.equals(u.getId());
    }

    private static String nome(Usuario u) {
        return u == null ? null : u.getNome();
    }

    private static int nz(Integer valor) {
        return valor == null ? 0 : valor;
    }

    private static long dias(LocalDateTime de, LocalDateTime ate) {
        if (de == null || ate == null) return 0;
        return Math.max(0, ChronoUnit.DAYS.between(de.toLocalDate(), ate.toLocalDate()));
    }

    @SafeVarargs
    private static <T> T primeiro(T... valores) {
        for (T v : valores) {
            if (v != null) return v;
        }
        return null;
    }

    /** Ordem alfabética do português, sem distinguir maiúsculas. */
    private static Collator collator() {
        Collator c = Collator.getInstance(PT_BR);
        c.setStrength(Collator.SECONDARY);
        return c;
    }

    private static String semAcento(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
