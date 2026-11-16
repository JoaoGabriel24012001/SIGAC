package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static br.edu.ifba.atividades_complementares.Fabrica.registro;
import static br.edu.ifba.atividades_complementares.Fabrica.tipo;
import static br.edu.ifba.atividades_complementares.Fabrica.tipoNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.unidade;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.request.RegistroAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.ProgressoBarema;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("RegistroAtividadeService — regras do registro e da submissão de atividades")
class RegistroAtividadeServiceImplTest {

    @Mock private RegistroAtividadeRepository registroRepository;
    @Mock private ComprovanteRepository comprovanteRepository;
    @Mock private DiscenteRepository discenteRepository;
    @Mock private BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    @Mock private BaremaCategoriaRepository baremaCategoriaRepository;
    @Mock private SubmissaoRepository submissaoRepository;
    @Mock private ArmazenamentoArquivoService armazenamento;
    @Mock private NotificacaoService notificacaoService;

    @InjectMocks
    private RegistroAtividadeServiceImpl servico;

    private Barema barema;
    private Discente discente;
    private Categoria ensino;
    private TipoAtividade monitoria;
    private BaremaTipoAtividade monitoriaNoBarema;

    @BeforeEach
    void preparar() {
        barema = barema(200, 3);
        discente = discente(barema);
        ensino = categoria("Ensino");
        monitoria = tipo("Monitoria", ensino);
        // 30h por registro, até 3 utilizações
        monitoriaNoBarema = tipoNoBarema(barema, monitoria, unidade("Semestre"), 30, 3, 1);
    }

    private RegistroAtividadeRequest pedido(int quantidade) {
        RegistroAtividadeRequest r = new RegistroAtividadeRequest();
        r.setTipoAtividadeId(monitoria.getId());
        r.setDescricao("  Monitoria de Algoritmos  ");
        r.setDataInicio(LocalDate.now().minusMonths(6));
        r.setDataFim(LocalDate.now().minusMonths(1));
        r.setQuantidadeUtilizacoes(quantidade);
        return r;
    }

    private static MultipartFile arquivo(String nome) {
        MultipartFile f = mock(MultipartFile.class);
        lenient().when(f.isEmpty()).thenReturn(false);
        lenient().when(f.getOriginalFilename()).thenReturn(nome);
        lenient().when(f.getContentType()).thenReturn("application/pdf");
        lenient().when(f.getSize()).thenReturn(2048L);
        return f;
    }

    private void discenteSemSubmissaoEmAberto() {
        when(discenteRepository.findById(discente.getId())).thenReturn(Optional.of(discente));
        when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());
    }

    private void tipoNoBaremaDoDiscente() {
        when(baremaTipoAtividadeRepository.findById(new BaremaTipoAtividadeId(barema.getId(), monitoria.getId())))
                .thenReturn(Optional.of(monitoriaNoBarema));
    }

    @Nested
    @DisplayName("Registro de atividade")
    class Registro {

        @Test
        @DisplayName("discente sem barema não registra atividade")
        void semBarema() {
            discente.setBarema(null);
            when(discenteRepository.findById(discente.getId())).thenReturn(Optional.of(discente));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(arquivo("c.pdf"))));
            assertTrue(ex.getMessage().contains("não possui um barema vinculado"));
        }

        @Test
        @DisplayName("com submissão em análise, nada pode ser registrado")
        void submissaoEmAnalise() {
            when(discenteRepository.findById(discente.getId())).thenReturn(Optional.of(discente));
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList()))
                    .thenReturn(Optional.of(new Submissao()));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(arquivo("c.pdf"))));
            assertTrue(ex.getMessage().contains("submissão está em análise"));
        }

        @Test
        @DisplayName("exige ao menos um comprovante (campos vazios do formulário não contam)")
        void exigeComprovante() {
            discenteSemSubmissaoEmAberto();
            MultipartFile vazio = mock(MultipartFile.class);
            when(vazio.isEmpty()).thenReturn(true);

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(vazio)));
            assertEquals("Anexe ao menos um comprovante da atividade.", ex.getMessage());
        }

        @Test
        @DisplayName("aceita no máximo 10 comprovantes por registro")
        void maximoDeComprovantes() {
            discenteSemSubmissaoEmAberto();
            List<MultipartFile> onze = new ArrayList<>();
            for (int i = 0; i < 11; i++) onze.add(arquivo("c" + i + ".pdf"));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), onze));
            assertTrue(ex.getMessage().contains("no máximo 10 comprovantes"));
        }

        @Test
        @DisplayName("data de início no futuro é recusada")
        void inicioNoFuturo() {
            discenteSemSubmissaoEmAberto();
            RegistroAtividadeRequest p = pedido(1);
            p.setDataInicio(LocalDate.now().plusDays(1));
            p.setDataFim(null);

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), p, List.of(arquivo("c.pdf"))));
            assertEquals("A data de início não pode estar no futuro.", ex.getMessage());
        }

        @Test
        @DisplayName("término anterior ao início é recusado")
        void terminoAntesDoInicio() {
            discenteSemSubmissaoEmAberto();
            RegistroAtividadeRequest p = pedido(1);
            p.setDataFim(p.getDataInicio().minusDays(1));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), p, List.of(arquivo("c.pdf"))));
            assertEquals("A data de término não pode ser anterior à data de início.", ex.getMessage());
        }

        @Test
        @DisplayName("atividade anterior à matrícula no curso é recusada")
        void anteriorAMatricula() {
            discenteSemSubmissaoEmAberto();
            discente.setDataMatricula(LocalDate.now().minusMonths(2));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(arquivo("c.pdf"))));
            assertTrue(ex.getMessage().contains("antes da sua matrícula"));
        }

        @Test
        @DisplayName("tipo que não está no barema do discente é recusado")
        void tipoForaDoBarema() {
            discenteSemSubmissaoEmAberto();
            when(baremaTipoAtividadeRepository.findById(any())).thenReturn(Optional.empty());

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(arquivo("c.pdf"))));
            assertEquals("Este tipo de atividade não faz parte do seu barema.", ex.getMessage());
        }

        @Test
        @DisplayName("quantidade de utilizações precisa ser ao menos 1")
        void quantidadeMinima() {
            discenteSemSubmissaoEmAberto();
            tipoNoBaremaDoDiscente();

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(0), List.of(arquivo("c.pdf"))));
            assertEquals("A quantidade de utilizações deve ser ao menos 1.", ex.getMessage());
        }

        @Test
        @DisplayName("limite do tipo já atingido: nenhum novo registro")
        void limiteAtingido() {
            discenteSemSubmissaoEmAberto();
            tipoNoBaremaDoDiscente();
            when(registroRepository.somarUtilizacoes(eq(discente.getId()), eq(monitoria.getId()), anyList()))
                    .thenReturn(3L);

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(1), List.of(arquivo("c.pdf"))));
            assertTrue(ex.getMessage().contains("já atingiu o limite de 3"));
        }

        @Test
        @DisplayName("quantidade acima do saldo informa quanto ainda cabe")
        void acimaDoSaldo() {
            discenteSemSubmissaoEmAberto();
            tipoNoBaremaDoDiscente();
            when(registroRepository.somarUtilizacoes(eq(discente.getId()), eq(monitoria.getId()), anyList()))
                    .thenReturn(1L);

            var ex = assertThrows(NegocioException.class,
                    () -> servico.registrar(discente.getId(), pedido(3), List.of(arquivo("c.pdf"))));
            assertTrue(ex.getMessage().contains("ainda pode registrar apenas 2 de um total de 3"));
        }

        @Test
        @DisplayName("registro válido: horas = valor por registro × utilizações, situação pendente")
        void registroValido() {
            discenteSemSubmissaoEmAberto();
            tipoNoBaremaDoDiscente();
            when(registroRepository.somarUtilizacoes(eq(discente.getId()), eq(monitoria.getId()), anyList()))
                    .thenReturn(1L);
            when(armazenamento.armazenar(any())).thenReturn("arquivo-armazenado.pdf");
            when(registroRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            var resposta = servico.registrar(discente.getId(), pedido(2), List.of(arquivo("certificado.pdf")));

            ArgumentCaptor<RegistroAtividade> salvo = ArgumentCaptor.forClass(RegistroAtividade.class);
            verify(registroRepository).save(salvo.capture());
            RegistroAtividade r = salvo.getValue();
            assertEquals(60, r.getValorComputado());
            assertEquals(2, r.getQuantidadeUtilizacoes());
            assertEquals(StatusRegistro.PENDENTE, r.getStatus());
            assertEquals("Monitoria de Algoritmos", r.getDescricao());
            assertEquals(barema, r.getBarema());
            assertEquals(1, r.getComprovantes().size());
            assertEquals("certificado.pdf", r.getComprovantes().get(0).getNomeOriginal());
            assertEquals(60, resposta.valorComputado());
        }

        @Test
        @DisplayName("se a gravação de um arquivo falha, os já gravados são apagados")
        void falhaNaGravacao() {
            discenteSemSubmissaoEmAberto();
            tipoNoBaremaDoDiscente();
            when(registroRepository.somarUtilizacoes(any(), any(), anyList())).thenReturn(0L);
            when(armazenamento.armazenar(any()))
                    .thenReturn("primeiro.pdf")
                    .thenThrow(new IllegalStateException("disco cheio"));

            assertThrows(IllegalStateException.class, () -> servico.registrar(discente.getId(), pedido(1),
                    List.of(arquivo("a.pdf"), arquivo("b.pdf"))));
            verify(armazenamento).excluir("primeiro.pdf");
            verify(registroRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Edição e exclusão")
    class Edicao {

        @Test
        @DisplayName("atividade já analisada não pode ser alterada")
        void analisadaNaoMuda() {
            RegistroAtividade aprovado = registro(discente, monitoria, 30, StatusRegistro.APROVADA);
            when(registroRepository.buscarDoDiscentePorId(aprovado.getId(), discente.getId()))
                    .thenReturn(Optional.of(aprovado));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.atualizar(aprovado.getId(), discente.getId(), pedido(1), List.of()));
            assertTrue(ex.getMessage().contains("já foi analisado"));
        }

        @Test
        @DisplayName("devolvida e corrigida volta a pendente; o limite desconsidera o próprio registro")
        void devolvidaVoltaAPendente() {
            RegistroAtividade devolvido = registro(discente, monitoria, 30, StatusRegistro.DEVOLVIDA);
            devolvido.setObservacaoAvaliador("Anexe o certificado completo.");
            devolvido.adicionarComprovante(Comprovante.builder().nomeOriginal("a.pdf").nomeArmazenado("a").tamanhoBytes(1024L).build());
            when(registroRepository.buscarDoDiscentePorId(devolvido.getId(), discente.getId()))
                    .thenReturn(Optional.of(devolvido));
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());
            tipoNoBaremaDoDiscente();
            when(registroRepository.somarUtilizacoesExceto(eq(discente.getId()), eq(monitoria.getId()), anyList(),
                    eq(devolvido.getId()))).thenReturn(1L);
            when(registroRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            servico.atualizar(devolvido.getId(), discente.getId(), pedido(2), List.of());

            assertEquals(StatusRegistro.PENDENTE, devolvido.getStatus());
            assertNull(devolvido.getObservacaoAvaliador());
            assertEquals(60, devolvido.getValorComputado());
        }

        @Test
        @DisplayName("o registro precisa manter ao menos um comprovante")
        void manterUmComprovante() {
            RegistroAtividade pendente = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            Comprovante unico = Comprovante.builder().nomeOriginal("a.pdf").nomeArmazenado("a").tamanhoBytes(1024L).build();
            pendente.adicionarComprovante(unico);
            unico.setId(java.util.UUID.randomUUID());
            when(comprovanteRepository.buscarDoDiscentePorId(unico.getId(), discente.getId()))
                    .thenReturn(Optional.of(unico));
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());

            var ex = assertThrows(NegocioException.class,
                    () -> servico.excluirComprovante(unico.getId(), discente.getId()));
            assertTrue(ex.getMessage().contains("ao menos um comprovante"));
            verify(armazenamento, never()).excluir(any());
        }
    }

    @Nested
    @DisplayName("Progresso e submissão")
    class Progresso {

        private Categoria pesquisa;
        private TipoAtividade iniciacao;

        @BeforeEach
        void categorias() {
            pesquisa = categoria("Pesquisa");
            iniciacao = tipo("Iniciação científica", pesquisa);
            lenient().when(baremaCategoriaRepository.findByBaremaId(barema.getId())).thenReturn(List.of(
                    categoriaNoBarema(barema, ensino, 60, 1),
                    categoriaNoBarema(barema, pesquisa, 80, 2)));
            lenient().when(discenteRepository.findById(discente.getId())).thenReturn(Optional.of(discente));
        }

        @Test
        @DisplayName("progresso respeita o teto de cada categoria e ignora as rejeitadas")
        void progresso() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 40, StatusRegistro.APROVADA),
                    registro(discente, monitoria, 40, StatusRegistro.PENDENTE),
                    registro(discente, iniciacao, 50, StatusRegistro.REJEITADA)));

            ProgressoBarema p = servico.obterProgresso(discente.getId());

            assertEquals(80, p.horasCadastradas());
            assertEquals(60, p.horasAproveitadas());
            assertEquals(1, p.categoriasPontuadas());
            assertEquals(List.of("Faltam 140h para completar as 200h exigidas.",
                    "Pontue em mais 2 categorias (mínimo de 3)."), p.pendencias());
        }

        @Test
        @DisplayName("não envia nova submissão com outra em análise")
        void submissaoEmAberto() {
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList()))
                    .thenReturn(Optional.of(new Submissao()));

            var ex = assertThrows(NegocioException.class, () -> servico.enviarSubmissao(discente.getId()));
            assertTrue(ex.getMessage().contains("já possui uma submissão"));
        }

        @Test
        @DisplayName("não envia depois de o parecer ter sido emitido")
        void jaConcluida() {
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());
            when(submissaoRepository.buscarPorStatus(discente.getId(), StatusSubmissao.CONCLUIDA))
                    .thenReturn(Optional.of(new Submissao()));

            var ex = assertThrows(NegocioException.class, () -> servico.enviarSubmissao(discente.getId()));
            assertTrue(ex.getMessage().contains("parecer foi emitido"));
        }

        @Test
        @DisplayName("não envia enquanto o barema não estiver cumprido")
        void requisitosPendentes() {
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());
            when(submissaoRepository.buscarPorStatus(discente.getId(), StatusSubmissao.CONCLUIDA))
                    .thenReturn(Optional.empty());
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(Collections.emptyList());

            var ex = assertThrows(NegocioException.class, () -> servico.enviarSubmissao(discente.getId()));
            assertTrue(ex.getMessage().startsWith("Os requisitos do barema ainda não foram cumpridos"));
            verify(notificacaoService, never()).notificarSubmissaoEnviada(any());
        }

        @Test
        @DisplayName("reenvio após devolução reaproveita a submissão e reinicia a triagem")
        void reenvio() {
            barema.setHorasTotaisExigidas(100);
            barema.setMinimoCategorias(2);
            RegistroAtividade r1 = registro(discente, monitoria, 60, StatusRegistro.APROVADA);
            RegistroAtividade r2 = registro(discente, iniciacao, 40, StatusRegistro.PENDENTE);
            Comprovante c = Comprovante.builder().nomeOriginal("a.pdf").nomeArmazenado("a").tamanhoBytes(1024L).build();
            c.setStatus(StatusComprovante.REJEITADO);
            r2.adicionarComprovante(c);
            Submissao devolvida = Submissao.builder().discente(discente).status(StatusSubmissao.DEVOLVIDA).build();
            when(submissaoRepository.buscarEmAberto(eq(discente.getId()), anyList())).thenReturn(Optional.empty());
            when(submissaoRepository.buscarPorStatus(discente.getId(), StatusSubmissao.CONCLUIDA))
                    .thenReturn(Optional.empty());
            when(submissaoRepository.buscarPorStatus(discente.getId(), StatusSubmissao.DEVOLVIDA))
                    .thenReturn(Optional.of(devolvida));
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(r1, r2));
            when(submissaoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            var resposta = servico.enviarSubmissao(discente.getId());

            assertEquals(StatusSubmissao.PRE_ANALISE, devolvida.getStatus());
            assertEquals(100, devolvida.getHorasNoEnvio());
            assertEquals(2, devolvida.getCategoriasNoEnvio());
            assertEquals(StatusComprovante.PENDENTE, c.getStatus());
            verify(notificacaoService).notificarSubmissaoEnviada(discente.getId());
            assertEquals("PRE_ANALISE", resposta.status());
        }
    }
}
