package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.comId;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static br.edu.ifba.atividades_complementares.Fabrica.registro;
import static br.edu.ifba.atividades_complementares.Fabrica.tipo;
import static br.edu.ifba.atividades_complementares.Fabrica.tipoNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.unidade;
import static br.edu.ifba.atividades_complementares.Fabrica.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifba.atividades_complementares.dto.request.AnaliseAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.request.CorrecaoAtividadeRequest;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.AcaoAnalise;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.AnaliseAvaliadorRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;
import br.edu.ifba.atividades_complementares.service.RegistroAtividadeService;

@ExtendWith(MockitoExtension.class)
@DisplayName("AvaliacaoService — validação das atividades pela comissão (RF15)")
class AvaliacaoServiceImplTest {

    @Mock private SubmissaoRepository submissaoRepository;
    @Mock private RegistroAtividadeRepository registroRepository;
    @Mock private BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    @Mock private AnaliseAvaliadorRepository analiseRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private RegistroAtividadeService registroService;
    @Mock private NotificacaoService notificacaoService;
    @Mock private BaremaCategoriaRepository baremaCategoriaRepository;

    private AvaliacaoServiceImpl servico;

    private Barema barema;
    private Discente discente;
    private Submissao submissao;
    private Usuario avaliadora, avaliador, coordenador;
    private AnaliseAvaliador analiseDela, analiseDele;
    private Categoria ensino, pesquisa;
    private TipoAtividade monitoria, iniciacao;

    @BeforeEach
    void preparar() {
        servico = new AvaliacaoServiceImpl(submissaoRepository, registroRepository, baremaTipoAtividadeRepository,
                analiseRepository, usuarioRepository, registroService, notificacaoService,
                new ApuradorBarema(baremaCategoriaRepository), new GeradorCodigoVerificacao());

        barema = barema(100, 2);
        discente = discente(barema);
        ensino = categoria("Ensino");
        pesquisa = categoria("Pesquisa");
        monitoria = tipo("Monitoria", ensino);
        iniciacao = tipo("Iniciação científica", pesquisa);
        submissao = comId(Submissao.builder().discente(discente).status(StatusSubmissao.EM_ANALISE).build());
        avaliadora = usuario("Maria Avaliadora", PerfilUsuario.AVALIADOR);
        avaliador = usuario("Jose Avaliador", PerfilUsuario.AVALIADOR);
        coordenador = usuario("Carla Coordenadora", PerfilUsuario.COORDENADOR);
        analiseDela = comId(AnaliseAvaliador.builder().submissao(submissao).avaliador(avaliadora).build());
        analiseDele = comId(AnaliseAvaliador.builder().submissao(submissao).avaliador(avaliador).build());

        lenient().when(submissaoRepository.buscarComDiscente(submissao.getId())).thenReturn(Optional.of(submissao));
        lenient().when(analiseRepository.buscarDoAvaliador(submissao.getId(), avaliadora.getId()))
                .thenReturn(Optional.of(analiseDela));
        lenient().when(analiseRepository.buscarDoAvaliador(submissao.getId(), avaliador.getId()))
                .thenReturn(Optional.of(analiseDele));
        lenient().when(usuarioRepository.findById(avaliadora.getId())).thenReturn(Optional.of(avaliadora));
        lenient().when(usuarioRepository.findById(coordenador.getId())).thenReturn(Optional.of(coordenador));
        lenient().when(baremaCategoriaRepository.findByBaremaId(barema.getId())).thenReturn(List.of(
                categoriaNoBarema(barema, ensino, 60, 1), categoriaNoBarema(barema, pesquisa, 80, 2)));
    }

    private AnaliseAtividadeRequest decisao(RegistroAtividade r, AcaoAnalise acao, String justificativa) {
        AnaliseAtividadeRequest req = new AnaliseAtividadeRequest();
        req.setRegistroId(r.getId());
        req.setAcao(acao);
        req.setJustificativa(justificativa);
        return req;
    }

    @Nested
    @DisplayName("Decisão sobre cada atividade")
    class Decisao {

        @Test
        @DisplayName("rejeitar ou devolver exige justificativa")
        void exigeJustificativa() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);

            for (AcaoAnalise acao : List.of(AcaoAnalise.REJEITAR, AcaoAnalise.DEVOLVER)) {
                var ex = assertThrows(NegocioException.class,
                        () -> servico.analisar(submissao.getId(), decisao(r, acao, "   "), avaliadora.getId()));
                assertTrue(ex.getMessage().contains("justificativa"));
            }
            assertEquals(StatusRegistro.PENDENTE, r.getStatus());
        }

        @Test
        @DisplayName("aprovar registra quem decidiu e reabre a assinatura dos demais")
        void aprovar() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(registroRepository.buscarDoDiscentePorId(r.getId(), discente.getId())).thenReturn(Optional.of(r));

            servico.analisar(submissao.getId(), decisao(r, AcaoAnalise.APROVAR, null), avaliadora.getId());

            assertEquals(StatusRegistro.APROVADA, r.getStatus());
            assertEquals(avaliadora, r.getAvaliadoPor());
            assertNotNull(r.getAvaliadoEm());
            verify(registroRepository).save(r);
            verify(analiseRepository).reabrirDemais(submissao.getId(), avaliadora.getId());
        }

        @Test
        @DisplayName("devolver guarda a justificativa para o discente")
        void devolver() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(registroRepository.buscarDoDiscentePorId(r.getId(), discente.getId())).thenReturn(Optional.of(r));

            servico.analisar(submissao.getId(), decisao(r, AcaoAnalise.DEVOLVER, " Certificado ilegível "),
                    avaliadora.getId());

            assertEquals(StatusRegistro.DEVOLVIDA, r.getStatus());
            assertEquals("Certificado ilegível", r.getObservacaoAvaliador());
        }

        @Test
        @DisplayName("submissão fora da etapa de análise não aceita decisões")
        void foraDaEtapa() {
            submissao.setStatus(StatusSubmissao.PRE_ANALISE);
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);

            var ex = assertThrows(NegocioException.class, () -> servico.analisar(submissao.getId(),
                    decisao(r, AcaoAnalise.APROVAR, null), avaliadora.getId()));
            assertTrue(ex.getMessage().contains("não aceita ações de análise"));
        }

        @Test
        @DisplayName("quem não integra a comissão da submissão não decide")
        void foraDaComissao() {
            Usuario outro = usuario("Outro Avaliador", PerfilUsuario.AVALIADOR);
            when(analiseRepository.buscarDoAvaliador(submissao.getId(), outro.getId())).thenReturn(Optional.empty());
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);

            var ex = assertThrows(NegocioException.class, () -> servico.analisar(submissao.getId(),
                    decisao(r, AcaoAnalise.APROVAR, null), outro.getId()));
            assertTrue(ex.getMessage().contains("não integra o colegiado"));
        }
    }

    @Nested
    @DisplayName("Correção de enquadramento")
    class Correcao {

        private BaremaTipoAtividade iniciacaoNoBarema;
        private RegistroAtividade r;

        @BeforeEach
        void preparar() {
            iniciacaoNoBarema = tipoNoBarema(barema, iniciacao, unidade("Projeto"), 40, 2, 1);
            r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(registroRepository.buscarDoDiscentePorId(r.getId(), discente.getId())).thenReturn(Optional.of(r));
            when(baremaTipoAtividadeRepository.findById(any())).thenReturn(Optional.of(iniciacaoNoBarema));
        }

        private CorrecaoAtividadeRequest correcao(int quantidade) {
            CorrecaoAtividadeRequest c = new CorrecaoAtividadeRequest();
            c.setRegistroId(r.getId());
            c.setTipoAtividadeId(iniciacao.getId());
            c.setQuantidadeUtilizacoes(quantidade);
            c.setJustificativa("Atividade é de pesquisa, não de ensino.");
            return c;
        }

        @Test
        @DisplayName("reclassifica, recalcula as horas e preserva o enquadramento original")
        void reclassifica() {
            when(registroRepository.somarUtilizacoesExceto(eq(discente.getId()), eq(iniciacao.getId()), anyList(),
                    eq(r.getId()))).thenReturn(0L);

            servico.corrigir(submissao.getId(), correcao(2), avaliadora.getId());

            assertEquals(iniciacao, r.getTipoAtividade());
            assertEquals(80, r.getValorComputado());
            assertEquals(monitoria, r.getTipoAtividadeOriginal());
            assertEquals(avaliadora, r.getCorrigidoPor());
            verify(analiseRepository).reabrirDemais(submissao.getId(), avaliadora.getId());
        }

        @Test
        @DisplayName("respeita o limite de utilizações do novo tipo")
        void limiteDoNovoTipo() {
            when(registroRepository.somarUtilizacoesExceto(eq(discente.getId()), eq(iniciacao.getId()), anyList(),
                    eq(r.getId()))).thenReturn(1L);

            var ex = assertThrows(NegocioException.class,
                    () -> servico.corrigir(submissao.getId(), correcao(2), avaliadora.getId()));
            assertTrue(ex.getMessage().contains("O máximo que cabe neste registro é 1"));
            assertEquals(monitoria, r.getTipoAtividade());
        }
    }

    @Nested
    @DisplayName("Assinaturas e dispensa")
    class Assinaturas {

        @Test
        @DisplayName("não conclui a própria análise com atividades sem decisão")
        void pendentes() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 30, StatusRegistro.APROVADA),
                    registro(discente, monitoria, 30, StatusRegistro.PENDENTE)));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.concluirMinhaAnalise(submissao.getId(), avaliadora.getId()));
            assertTrue(ex.getMessage().contains("1 atividade(s) sem decisão"));
            assertNull(analiseDela.getConcluidaEm());
        }

        @Test
        @DisplayName("com todas as decisões tomadas, a análise é assinada")
        void assina() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 30, StatusRegistro.APROVADA)));

            servico.concluirMinhaAnalise(submissao.getId(), avaliadora.getId());

            assertNotNull(analiseDela.getConcluidaEm());
            verify(analiseRepository).save(analiseDela);
        }

        @Test
        @DisplayName("dispensa exige motivo")
        void dispensaSemMotivo() {
            var ex = assertThrows(NegocioException.class, () -> servico.dispensarAvaliador(
                    submissao.getId(), avaliador.getId(), " ", coordenador.getId()));
            assertEquals("Informe o motivo da dispensa.", ex.getMessage());
        }

        @Test
        @DisplayName("um avaliador não dispensa outro")
        void avaliadorNaoDispensaOutro() {
            var ex = assertThrows(NegocioException.class, () -> servico.dispensarAvaliador(
                    submissao.getId(), avaliador.getId(), "Férias", avaliadora.getId()));
            assertTrue(ex.getMessage().contains("só pode dispensar a si mesmo"));
        }

        @Test
        @DisplayName("o último avaliador ativo não pode ser dispensado")
        void ultimoAvaliador() {
            analiseDela.dispensar("Licença");
            when(analiseRepository.listarDaSubmissao(submissao.getId())).thenReturn(List.of(analiseDela, analiseDele));

            var ex = assertThrows(NegocioException.class, () -> servico.dispensarAvaliador(
                    submissao.getId(), avaliador.getId(), "Férias", coordenador.getId()));
            assertTrue(ex.getMessage().contains("ao menos um avaliador"));
        }

        @Test
        @DisplayName("o coordenador dispensa um avaliador da comissão")
        void coordenadorDispensa() {
            when(analiseRepository.listarDaSubmissao(submissao.getId())).thenReturn(List.of(analiseDela, analiseDele));

            servico.dispensarAvaliador(submissao.getId(), avaliador.getId(), " Férias ", coordenador.getId());

            assertTrue(analiseDele.isDispensado());
            assertEquals("Férias", analiseDele.getMotivoDispensa());
        }
    }

    @Nested
    @DisplayName("Encerramento da avaliação e parecer")
    class Encerramento {

        @BeforeEach
        void todosAssinaram() {
            analiseDela.concluir();
            analiseDele.concluir();
            lenient().when(analiseRepository.listarDaSubmissao(submissao.getId()))
                    .thenReturn(List.of(analiseDela, analiseDele));
        }

        @Test
        @DisplayName("não encerra enquanto faltar assinatura")
        void faltaAssinatura() {
            analiseDele.reabrir();

            var ex = assertThrows(NegocioException.class,
                    () -> servico.concluirAvaliacaoFinal(submissao.getId(), avaliadora.getId()));
            assertEquals("Ainda falta a conclusão de: Jose Avaliador.", ex.getMessage());
        }

        @Test
        @DisplayName("com atividades devolvidas, a submissão volta ao discente")
        void devolvidas() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                    registro(discente, iniciacao, 40, StatusRegistro.DEVOLVIDA)));

            servico.concluirAvaliacaoFinal(submissao.getId(), avaliadora.getId());

            assertEquals(StatusSubmissao.DEVOLVIDA, submissao.getStatus());
            assertNull(submissao.getCodigoVerificacao());
            verify(notificacaoService).notificarAtividadeDevolvida(eq(discente.getId()), eq("1 atividade(s)"), anyString());
        }

        @Test
        @DisplayName("sem devoluções, mas com o barema descumprido, também volta ao discente")
        void baremaNaoFecha() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                    registro(discente, iniciacao, 40, StatusRegistro.REJEITADA)));

            servico.concluirAvaliacaoFinal(submissao.getId(), avaliadora.getId());

            assertEquals(StatusSubmissao.DEVOLVIDA, submissao.getStatus());
            verify(notificacaoService).notificarValidacaoConcluida(eq(discente.getId()), anyString());
        }

        @Test
        @DisplayName("barema cumprido: conclui e grava o parecer com código de verificação")
        void conclui() {
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(
                    registro(discente, monitoria, 60, StatusRegistro.APROVADA),
                    registro(discente, iniciacao, 40, StatusRegistro.APROVADA)));

            servico.concluirAvaliacaoFinal(submissao.getId(), avaliadora.getId());

            assertEquals(StatusSubmissao.CONCLUIDA, submissao.getStatus());
            assertEquals(12, submissao.getCodigoVerificacao().length());
            assertNotNull(submissao.getParecerEmitidoEm());
            assertTrue(submissao.getParecerSnapshot().contains("\"horasAproveitadas\":100"));
            assertEquals(avaliadora, submissao.getAnalisadoPor());
            verify(notificacaoService).notificarValidacaoConcluida(eq(discente.getId()), anyString());
            verify(notificacaoService, never()).notificarAtividadeDevolvida(any(), any(), any());
        }
    }
}
