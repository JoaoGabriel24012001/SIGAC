package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static br.edu.ifba.atividades_complementares.Fabrica.categoriaNoBarema;
import static br.edu.ifba.atividades_complementares.Fabrica.usuario;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaVersao;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaVersaoRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.RegistroAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("BaremaVersaoService — histórico de versões do barema (RF12)")
class BaremaVersaoServiceImplTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Mock private BaremaVersaoRepository versaoRepository;
    @Mock private BaremaCategoriaRepository baremaCategoriaRepository;
    @Mock private BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    @Mock private DiscenteRepository discenteRepository;
    @Mock private RegistroAtividadeRepository registroAtividadeRepository;
    @Mock private UsuarioRepository usuarioRepository;

    @InjectMocks
    private BaremaVersaoServiceImpl servico;

    private Barema barema;
    private Categoria ensino;
    private Usuario coordenador;

    @BeforeEach
    void preparar() {
        barema = barema(200, 3);
        ensino = categoria("Ensino");
        coordenador = usuario("Carla Coordenadora", PerfilUsuario.COORDENADOR);
    }

    private void configuracaoAtual(int teto) {
        List<BaremaCategoria> cats = List.of(categoriaNoBarema(barema, ensino, teto, 1));
        when(baremaCategoriaRepository.findByBaremaIdOrderByOrdemExibicaoAsc(barema.getId())).thenReturn(cats);
        when(baremaTipoAtividadeRepository.buscarDoBaremaComDetalhes(barema.getId())).thenReturn(List.of());
    }

    private void comAtividadesValidadas(boolean validadas) {
        when(registroAtividadeRepository.existsByBaremaIdAndStatus(barema.getId(), StatusRegistro.APROVADA))
                .thenReturn(validadas);
    }

    private BaremaVersao versao(int numero, BaremaSnapshot regras) {
        BaremaVersao v = BaremaVersao.builder().barema(barema).numero(numero).descricao("v" + numero)
                .snapshot(JSON.writeValueAsString(regras)).build();
        v.setCriadoEm(LocalDateTime.of(2026, 11, numero, 10, 0));
        return v;
    }

    @Test
    @DisplayName("barema sem atividades validadas não é versionado")
    void semAtividadesValidadas() {
        comAtividadesValidadas(false);

        assertNull(servico.capturar(barema));
        assertEquals(Optional.empty(), servico.registrar(barema, null, "Dados gerais alterados", coordenador.getId()));
        verifyNoInteractions(versaoRepository, baremaCategoriaRepository);
    }

    @Test
    @DisplayName("alteração que não muda as regras não cria versão")
    void semMudanca() {
        comAtividadesValidadas(true);
        when(baremaCategoriaRepository.findByBaremaIdOrderByOrdemExibicaoAsc(barema.getId()))
                .thenReturn(List.of(categoriaNoBarema(barema, ensino, 60, 1)));
        when(baremaTipoAtividadeRepository.buscarDoBaremaComDetalhes(barema.getId())).thenReturn(List.of());

        BaremaSnapshot antes = servico.capturar(barema);
        assertEquals(Optional.empty(), servico.registrar(barema, antes, "Dados gerais alterados", coordenador.getId()));
        verify(versaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("primeira alteração registrada guarda as regras anteriores (v1) e as novas (v2)")
    void primeiraAlteracao() {
        comAtividadesValidadas(true);
        configuracaoAtual(60);
        BaremaSnapshot antes = servico.capturar(barema);

        // A alteração: horas exigidas e teto da categoria
        barema.setHorasTotaisExigidas(220);
        configuracaoAtual(80);
        when(versaoRepository.findTopByBaremaIdOrderByNumeroDesc(barema.getId())).thenReturn(Optional.empty());
        when(usuarioRepository.getReferenceById(coordenador.getId())).thenReturn(coordenador);

        assertEquals(Optional.of(2), servico.registrar(barema, antes, "Dados gerais alterados", coordenador.getId()));

        ArgumentCaptor<BaremaVersao> gravadas = ArgumentCaptor.forClass(BaremaVersao.class);
        verify(versaoRepository, times(2)).save(gravadas.capture());
        BaremaVersao v1 = gravadas.getAllValues().get(0), v2 = gravadas.getAllValues().get(1);
        assertEquals(1, v1.getNumero());
        assertNull(v1.getRegistradoPor());
        assertEquals(200, BaremaVersaoServiceImpl.ler(v1.getSnapshot()).horasTotaisExigidas());
        assertEquals(2, v2.getNumero());
        assertSame(coordenador, v2.getRegistradoPor());
        assertEquals("Dados gerais alterados", v2.getDescricao());
        BaremaSnapshot novas = BaremaVersaoServiceImpl.ler(v2.getSnapshot());
        assertEquals(220, novas.horasTotaisExigidas());
        assertEquals(80, novas.categorias().get(0).horasMaximas());
    }

    @Test
    @DisplayName("com histórico, cada alteração acrescenta uma versão")
    void alteracaoSeguinte() {
        comAtividadesValidadas(true);
        configuracaoAtual(60);
        BaremaSnapshot antes = servico.capturar(barema);
        when(versaoRepository.findTopByBaremaIdOrderByNumeroDesc(barema.getId()))
                .thenReturn(Optional.of(versao(3, antes)));
        configuracaoAtual(70);

        assertEquals(Optional.of(4), servico.registrar(barema, antes, "Categorias e tipos de atividade alterados", null));
        verify(versaoRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("se algo mudou sem registro desde a última versão, o estado anterior também é guardado")
    void lacunaNoHistorico() {
        comAtividadesValidadas(true);
        configuracaoAtual(60);
        BaremaSnapshot antes = servico.capturar(barema);
        BaremaSnapshot antigo = new BaremaSnapshot("Outro nome", (short) 2024, 180, 3, null, antes.categorias());
        when(versaoRepository.findTopByBaremaIdOrderByNumeroDesc(barema.getId()))
                .thenReturn(Optional.of(versao(1, antigo)));
        configuracaoAtual(70);

        assertEquals(Optional.of(3), servico.registrar(barema, antes, "Categorias e tipos de atividade alterados", null));

        ArgumentCaptor<BaremaVersao> gravadas = ArgumentCaptor.forClass(BaremaVersao.class);
        verify(versaoRepository, times(2)).save(gravadas.capture());
        assertEquals(BaremaVersaoServiceImpl.DESCRICAO_LACUNA, gravadas.getAllValues().get(0).getDescricao());
        assertEquals(2, gravadas.getAllValues().get(0).getNumero());
    }

    @Test
    @DisplayName("o histórico marca a versão em vigor e descreve o que mudou em cada uma")
    void historico() {
        BaremaSnapshot v1 = new BaremaSnapshot("PPC 2024", (short) 2024, 200, 3, null, List.of());
        BaremaSnapshot v2 = new BaremaSnapshot("PPC 2024", (short) 2024, 220, 3, null, List.of());
        BaremaVersao segunda = versao(2, v2);
        segunda.setRegistradoPor(coordenador);
        when(versaoRepository.buscarHistorico(barema.getId())).thenReturn(List.of(segunda, versao(1, v1)));

        var historico = servico.historico(barema.getId());

        assertEquals(2, historico.size());
        assertTrue(historico.get(0).atual());
        assertEquals("Carla Coordenadora", historico.get(0).registradaPor());
        assertEquals(List.of("Horas exigidas: 200h → 220h"), historico.get(0).alteracoes());
        assertFalse(historico.get(1).atual());
        assertEquals(List.of(), historico.get(1).alteracoes());
        assertNull(historico.get(1).registradaPor());
    }

    @Test
    @DisplayName("uso do barema: discentes, atividades e versão atual")
    void uso() {
        when(discenteRepository.countByBaremaId(barema.getId())).thenReturn(147L);
        when(registroAtividadeRepository.countByBaremaId(barema.getId())).thenReturn(1493L);
        comAtividadesValidadas(true);
        when(versaoRepository.findTopByBaremaIdOrderByNumeroDesc(barema.getId()))
                .thenReturn(Optional.of(versao(2, new BaremaSnapshot("x", (short) 2024, 1, 0, null, List.of()))));

        var uso = servico.uso(barema.getId());

        assertTrue(uso.isEmUso());
        assertTrue(uso.isVersionado());
        assertFalse(uso.isExcluivel());
        assertEquals(2, uso.versaoAtual());
    }
}
