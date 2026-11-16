package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.request.FiltroBarema;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.exception.BaremaVinculadoException;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaVersaoRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;

@ExtendWith(MockitoExtension.class)
@DisplayName("BaremaService — edição, exclusão, inativação e consulta de baremas (RF12–RF14)")
class BaremaServiceImplTest {

    private static final ZoneId FUSO = ZoneId.of("America/Bahia");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 16, 9, 30);

    @Mock private BaremaRepository baremaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private DiscenteRepository discenteRepository;
    @Mock private BaremaVersaoRepository versaoRepository;
    @Mock private BaremaVersaoService versaoService;

    private BaremaServiceImpl servico;
    private Barema barema;
    private final UUID coordenadorId = UUID.randomUUID();

    @BeforeEach
    void preparar() {
        servico = new BaremaServiceImpl(baremaRepository, usuarioRepository, discenteRepository, versaoRepository,
                versaoService, Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));
        barema = barema(200, 3);
        barema.setCodImportacao("1288");
    }

    private void existe() {
        when(baremaRepository.findById(barema.getId())).thenReturn(Optional.of(barema));
    }

    private BaremaRequest pedido(int horas) {
        return new BaremaRequest(barema.getNome(), barema.getAnoPpc(), horas, barema.getMinimoCategorias(), " 1288 ");
    }

    private static UsoBarema uso(long discentes, long atividades, boolean validadas) {
        return new UsoBarema(discentes, atividades, validadas, null);
    }

    @Nested
    @DisplayName("Edição (RF12)")
    class Edicao {

        @BeforeEach
        void codigoProprio() {
            existe();
            when(baremaRepository.findByCodImportacao("1288")).thenReturn(Optional.of(barema));
        }

        @Test
        @DisplayName("barema em uso só é alterado com confirmação")
        void exigeConfirmacao() {
            when(versaoService.uso(barema.getId())).thenReturn(uso(147, 1493, true));

            var ex = assertThrows(NegocioException.class,
                    () -> servico.atualizar(barema.getId(), pedido(210), coordenadorId, false));
            assertTrue(ex.getMessage().contains("atribuído a 147 discente(s)"));
            assertEquals(200, barema.getHorasTotaisExigidas());
            verify(baremaRepository, never()).save(any());
            verify(versaoService, never()).capturar(any());
        }

        @Test
        @DisplayName("com confirmação, aplica e registra no histórico")
        void confirmada() {
            BaremaSnapshot antes = new BaremaSnapshot("PPC", (short) 2024, 200, 3, "1288", List.of());
            when(versaoService.uso(barema.getId())).thenReturn(uso(147, 1493, true));
            when(versaoService.capturar(barema)).thenReturn(antes);
            when(baremaRepository.save(barema)).thenReturn(barema);

            var resposta = servico.atualizar(barema.getId(), pedido(210), coordenadorId, true);

            assertEquals(210, resposta.horasTotaisExigidas());
            assertEquals("1288", barema.getCodImportacao());
            verify(versaoService).registrar(barema, antes, BaremaServiceImpl.DESCRICAO_DADOS_GERAIS, coordenadorId);
        }

        @Test
        @DisplayName("barema sem discentes é alterado sem pedir confirmação")
        void semUso() {
            when(versaoService.uso(barema.getId())).thenReturn(uso(0, 0, false));
            when(baremaRepository.save(barema)).thenReturn(barema);

            servico.atualizar(barema.getId(), pedido(210), coordenadorId, false);

            assertEquals(210, barema.getHorasTotaisExigidas());
            verify(versaoService).registrar(eq(barema), eq(null), anyString(), eq(coordenadorId));
        }

        @Test
        @DisplayName("salvar sem mudanças não pede confirmação nem gera versão")
        void semMudancas() {
            servico.atualizar(barema.getId(), pedido(200), coordenadorId, false);

            verify(versaoService, never()).uso(any());
            verify(baremaRepository, never()).save(any());
        }
    }

    @Test
    @DisplayName("não cria dois baremas para o mesmo ano de PPC")
    void anoRepetido() {
        when(baremaRepository.existsByAnoPpc((short) 2024)).thenReturn(true);

        var ex = assertThrows(NegocioException.class, () -> servico.criar(pedido(200), coordenadorId));
        assertTrue(ex.getMessage().contains("ano 2024"));
    }

    @Test
    @DisplayName("código de importação não pode repetir o de outro barema")
    void codigoRepetido() {
        Barema outro = barema(100, 0);
        when(baremaRepository.existsByAnoPpc((short) 2024)).thenReturn(false);
        when(baremaRepository.findByCodImportacao("1288")).thenReturn(Optional.of(outro));

        assertThrows(NegocioException.class, () -> servico.criar(pedido(200), coordenadorId));
    }

    @Nested
    @DisplayName("Exclusão e inativação (RF13)")
    class Exclusao {

        @Test
        @DisplayName("barema com discentes ou atividades não é excluído e pode ser inativado")
        void comVinculos() {
            existe();
            when(versaoService.uso(barema.getId())).thenReturn(uso(12, 40, true));

            var ex = assertThrows(BaremaVinculadoException.class, () -> servico.excluir(barema.getId()));
            assertTrue(ex.getMessage().contains("12 discente(s) e a 40 atividade(s)"));
            assertTrue(ex.getMessage().contains("Você pode inativá-lo"));
            assertTrue(ex.isAtivo());
            assertEquals(barema.getId(), ex.getBaremaId());
            verify(baremaRepository, never()).delete(any());
        }

        @Test
        @DisplayName("barema já inativo com vínculos: a mensagem não oferece nova inativação")
        void inativoComVinculos() {
            barema.inativar(AGORA);
            existe();
            when(versaoService.uso(barema.getId())).thenReturn(uso(3, 0, false));

            var ex = assertThrows(BaremaVinculadoException.class, () -> servico.excluir(barema.getId()));
            assertFalse(ex.isAtivo());
            assertTrue(ex.getMessage().contains("já está inativo"));
        }

        @Test
        @DisplayName("barema sem vínculos é excluído")
        void semVinculos() {
            existe();
            when(versaoService.uso(barema.getId())).thenReturn(uso(0, 0, false));

            servico.excluir(barema.getId());

            verify(baremaRepository).delete(barema);
            verify(baremaRepository).flush();
        }

        @Test
        @DisplayName("barema inexistente")
        void inexistente() {
            UUID id = UUID.randomUUID();
            when(baremaRepository.findById(id)).thenReturn(Optional.empty());

            assertThrows(RecursoNaoEncontradoException.class, () -> servico.excluir(id));
        }

        @Test
        @DisplayName("inativar registra a data; reativar desfaz")
        void inativarEReativar() {
            existe();

            assertEquals(barema.getNome(), servico.inativar(barema.getId()));
            assertFalse(barema.isAtivo());
            assertEquals(AGORA, barema.getInativadoEm());

            servico.reativar(barema.getId());
            assertTrue(barema.isAtivo());
            assertNull(barema.getInativadoEm());
            verify(baremaRepository, org.mockito.Mockito.times(2)).save(barema);
        }

        @Test
        @DisplayName("não inativa o que já está inativo nem reativa o que está ativo")
        void estadosRepetidos() {
            existe();

            assertThrows(NegocioException.class, () -> servico.reativar(barema.getId()));
            barema.inativar(AGORA);
            assertThrows(NegocioException.class, () -> servico.inativar(barema.getId()));
        }
    }

    @Nested
    @DisplayName("Consulta (RF14)")
    class Consulta {

        @Test
        @DisplayName("lista com filtro, número de discentes e versão atual")
        void listar() {
            Barema antigo = barema(180, 2);
            antigo.setAnoPpc((short) 2017);
            antigo.inativar(AGORA);
            when(baremaRepository.findAllByOrderByAnoPpcDesc()).thenReturn(List.of(barema, antigo));
            when(discenteRepository.contarPorBarema()).thenReturn(List.<Object[]>of(new Object[]{barema.getId(), 147L}));
            when(versaoRepository.versaoAtualPorBarema()).thenReturn(List.<Object[]>of(new Object[]{barema.getId(), 3}));

            var todos = servico.listar(FiltroBarema.vazio());
            assertEquals(2, todos.size());
            assertEquals(147, todos.get(0).discentesVinculados());
            assertEquals(3, todos.get(0).versaoAtual());
            assertEquals(0, todos.get(1).discentesVinculados());
            assertNull(todos.get(1).versaoAtual());

            var inativos = servico.listar(FiltroBarema.de(null, "INATIVO", null));
            assertEquals(1, inativos.size());
            assertEquals((short) 2017, inativos.get(0).anoPpc());
        }

        @Test
        @DisplayName("anos de PPC distintos, do mais recente ao mais antigo")
        void anos() {
            Barema b2017 = barema(180, 2);
            b2017.setAnoPpc((short) 2017);
            when(baremaRepository.findAllByOrderByAnoPpcDesc()).thenReturn(List.of(b2017, barema));

            assertEquals(List.of((short) 2024, (short) 2017), servico.anosPpc());
            verifyNoInteractions(versaoService);
        }
    }
}
