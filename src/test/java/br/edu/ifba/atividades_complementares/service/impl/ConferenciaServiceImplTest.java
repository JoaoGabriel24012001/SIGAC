package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.comId;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static br.edu.ifba.atividades_complementares.Fabrica.registro;
import static br.edu.ifba.atividades_complementares.Fabrica.tipo;
import static br.edu.ifba.atividades_complementares.Fabrica.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Submissao;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.AcaoComprovante;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.ComprovanteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import br.edu.ifba.atividades_complementares.service.NotificacaoService;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConferenciaService — pré-análise e conferência dos comprovantes")
class ConferenciaServiceImplTest {

    @Mock private SubmissaoRepository submissaoRepository;
    @Mock private ComprovanteRepository comprovanteRepository;
    @Mock private RegistroAtividadeRepository registroRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ArmazenamentoArquivoService armazenamento;
    @Mock private NotificacaoService notificacaoService;
    @Mock private BaremaCategoriaRepository baremaCategoriaRepository;

    private ConferenciaServiceImpl servico;
    private Barema barema;
    private Discente discente;
    private Submissao submissao;
    private Usuario avaliador;
    private Categoria ensino, pesquisa;
    private TipoAtividade monitoria, iniciacao;

    @BeforeEach
    void preparar() {
        servico = new ConferenciaServiceImpl(submissaoRepository, comprovanteRepository, registroRepository,
                usuarioRepository, new ApuradorBarema(baremaCategoriaRepository), armazenamento, notificacaoService);
        barema = barema(100, 2);
        discente = discente(barema);
        submissao = comId(Submissao.builder().discente(discente).status(StatusSubmissao.PRE_ANALISE).build());
        avaliador = usuario("Maria Avaliadora", PerfilUsuario.AVALIADOR);
        ensino = categoria("Ensino");
        pesquisa = categoria("Pesquisa");
        monitoria = tipo("Monitoria", ensino);
        iniciacao = tipo("Iniciação científica", pesquisa);
        lenient().when(submissaoRepository.buscarComDiscente(submissao.getId())).thenReturn(Optional.of(submissao));
        lenient().when(usuarioRepository.findById(avaliador.getId())).thenReturn(Optional.of(avaliador));
        lenient().when(baremaCategoriaRepository.findByBaremaId(barema.getId())).thenReturn(List.of(
                categoriaNoBarema(barema, ensino, 60, 1), categoriaNoBarema(barema, pesquisa, 80, 2)));
    }

    private Comprovante comprovante(RegistroAtividade r, StatusComprovante status) {
        Comprovante c = comId(Comprovante.builder().nomeOriginal("certificado.pdf").nomeArmazenado("arq")
                .tamanhoBytes(1024L).build());
        c.setStatus(status);
        r.adicionarComprovante(c);
        return c;
    }

    private void encontrado(Comprovante c) {
        when(comprovanteRepository.buscarComRegistro(c.getId())).thenReturn(Optional.of(c));
    }

    @Nested
    @DisplayName("Decisão sobre comprovantes")
    class Decisao {

        @Test
        @DisplayName("na pré-análise, o avaliador encaminha um comprovante para a conferência")
        void encaminha() {
            Comprovante c = comprovante(registro(discente, monitoria, 30, StatusRegistro.PENDENTE), StatusComprovante.PENDENTE);
            encontrado(c);

            servico.decidirComprovante(submissao.getId(), c.getId(), AcaoComprovante.ENVIAR_CONFERENCIA, null,
                    avaliador.getId());

            assertEquals(StatusComprovante.EM_CONFERENCIA, c.getStatus());
            assertEquals(avaliador, c.getAvaliadoPor());
        }

        @Test
        @DisplayName("rejeitar não é ação da pré-análise")
        void rejeitarNaPreAnalise() {
            var ex = assertThrows(NegocioException.class, () -> servico.decidirComprovante(submissao.getId(),
                    java.util.UUID.randomUUID(), AcaoComprovante.REJEITAR, "ilegível", avaliador.getId()));
            assertTrue(ex.getMessage().contains("não é permitida na etapa"));
        }

        @Test
        @DisplayName("na conferência, rejeitar exige motivo")
        void rejeitarSemMotivo() {
            submissao.setStatus(StatusSubmissao.EM_CONFERENCIA);

            var ex = assertThrows(NegocioException.class, () -> servico.decidirComprovante(submissao.getId(),
                    java.util.UUID.randomUUID(), AcaoComprovante.REJEITAR, "  ", avaliador.getId()));
            assertTrue(ex.getMessage().contains("Informe o motivo"));
        }

        @Test
        @DisplayName("na conferência, só se decide o que foi encaminhado")
        void naoEncaminhado() {
            submissao.setStatus(StatusSubmissao.EM_CONFERENCIA);
            Comprovante c = comprovante(registro(discente, monitoria, 30, StatusRegistro.PENDENTE), StatusComprovante.PENDENTE);
            encontrado(c);

            var ex = assertThrows(NegocioException.class, () -> servico.decidirComprovante(submissao.getId(),
                    c.getId(), AcaoComprovante.CONFERIR, null, avaliador.getId()));
            assertTrue(ex.getMessage().contains("não foi encaminhado"));
        }

        @Test
        @DisplayName("comprovante de outro discente não pode ser decidido nesta submissão")
        void outroDiscente() {
            Discente outro = discente(barema);
            Comprovante c = comprovante(registro(outro, monitoria, 30, StatusRegistro.PENDENTE), StatusComprovante.PENDENTE);
            encontrado(c);

            var ex = assertThrows(NegocioException.class, () -> servico.decidirComprovante(submissao.getId(),
                    c.getId(), AcaoComprovante.CONFERIR, null, avaliador.getId()));
            assertTrue(ex.getMessage().contains("não pertence à submissão"));
            verify(comprovanteRepository, never()).save(any());
        }

        @Test
        @DisplayName("submissão fora da triagem não aceita decisões sobre comprovantes")
        void foraDaTriagem() {
            submissao.setStatus(StatusSubmissao.EM_ANALISE);

            assertThrows(NegocioException.class, () -> servico.decidirComprovante(submissao.getId(),
                    java.util.UUID.randomUUID(), AcaoComprovante.CONFERIR, null, avaliador.getId()));
        }
    }

    @Nested
    @DisplayName("Conclusão das etapas")
    class Conclusao {

        @Test
        @DisplayName("não conclui a pré-análise com comprovantes sem decisão")
        void preAnaliseComPendentes() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(comprovanteRepository.listarDoDiscente(discente.getId())).thenReturn(List.of(
                    comprovante(r, StatusComprovante.CONFERIDO), comprovante(r, StatusComprovante.PENDENTE)));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.concluirPreAnalise(submissao.getId(), avaliador.getId()));
            assertTrue(ex.getMessage().contains("1 comprovante(s) sem decisão"));
        }

        @Test
        @DisplayName("sem encaminhamentos, a pré-análise leva direto à análise da comissão")
        void preAnaliseParaAnalise() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(comprovanteRepository.listarDoDiscente(discente.getId()))
                    .thenReturn(List.of(comprovante(r, StatusComprovante.CONFERIDO)));

            servico.concluirPreAnalise(submissao.getId(), avaliador.getId());

            assertEquals(StatusSubmissao.EM_ANALISE, submissao.getStatus());
            assertEquals(avaliador, submissao.getPreAnalisePor());
        }

        @Test
        @DisplayName("com encaminhamentos, a pré-análise leva à conferência")
        void preAnaliseParaConferencia() {
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(comprovanteRepository.listarDoDiscente(discente.getId())).thenReturn(List.of(
                    comprovante(r, StatusComprovante.CONFERIDO), comprovante(r, StatusComprovante.EM_CONFERENCIA)));

            servico.concluirPreAnalise(submissao.getId(), avaliador.getId());

            assertEquals(StatusSubmissao.EM_CONFERENCIA, submissao.getStatus());
        }

        @Test
        @DisplayName("conferência concluída com o barema ainda cumprido segue para a análise")
        void conferenciaParaAnalise() {
            submissao.setStatus(StatusSubmissao.EM_CONFERENCIA);
            RegistroAtividade r1 = registro(discente, monitoria, 60, StatusRegistro.PENDENTE);
            RegistroAtividade r2 = registro(discente, iniciacao, 40, StatusRegistro.PENDENTE);
            comprovante(r1, StatusComprovante.CONFERIDO);
            comprovante(r2, StatusComprovante.REJEITADO);
            comprovante(r2, StatusComprovante.CONFERIDO);
            when(comprovanteRepository.listarDoDiscente(discente.getId())).thenReturn(List.of());
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(r1, r2));

            servico.concluirConferencia(submissao.getId(), avaliador.getId());

            assertEquals(StatusSubmissao.EM_ANALISE, submissao.getStatus());
            verify(notificacaoService, never()).notificarAtividadeDevolvida(any(), any(), any());
        }

        @Test
        @DisplayName("atividade com todos os comprovantes rejeitados deixa de contar e pode devolver a submissão")
        void conferenciaDevolve() {
            submissao.setStatus(StatusSubmissao.EM_CONFERENCIA);
            RegistroAtividade r1 = registro(discente, monitoria, 60, StatusRegistro.PENDENTE);
            RegistroAtividade r2 = registro(discente, iniciacao, 40, StatusRegistro.PENDENTE);
            comprovante(r1, StatusComprovante.CONFERIDO);
            Comprovante rejeitado = comprovante(r2, StatusComprovante.REJEITADO);
            when(comprovanteRepository.listarDoDiscente(discente.getId())).thenReturn(List.of(rejeitado));
            when(registroRepository.buscarDoDiscente(discente.getId())).thenReturn(List.of(r1, r2));

            servico.concluirConferencia(submissao.getId(), avaliador.getId());

            assertEquals(StatusSubmissao.DEVOLVIDA, submissao.getStatus());
            verify(notificacaoService).notificarAtividadeDevolvida(eq(discente.getId()), eq("1 comprovante(s)"), anyString());
        }

        @Test
        @DisplayName("não conclui a conferência com comprovantes aguardando decisão")
        void conferenciaComPendentes() {
            submissao.setStatus(StatusSubmissao.EM_CONFERENCIA);
            RegistroAtividade r = registro(discente, monitoria, 30, StatusRegistro.PENDENTE);
            when(comprovanteRepository.listarDoDiscente(discente.getId()))
                    .thenReturn(List.of(comprovante(r, StatusComprovante.EM_CONFERENCIA)));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.concluirConferencia(submissao.getId(), avaliador.getId()));
            assertTrue(ex.getMessage().contains("aguardando decisão"));
        }
    }
}
