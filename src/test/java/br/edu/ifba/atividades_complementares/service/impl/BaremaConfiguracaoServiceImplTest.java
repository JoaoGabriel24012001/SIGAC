package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.categoria;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaConfigForm;
import br.edu.ifba.atividades_complementares.dto.request.SalvarConfiguracaoRequest;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaSubcategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.SubcategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.TipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.UnidadeTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;

@ExtendWith(MockitoExtension.class)
@DisplayName("BaremaConfiguracaoService — alteração de categorias e tipos de barema em uso (RF12)")
class BaremaConfiguracaoServiceImplTest {

    @Mock private BaremaRepository baremaRepository;
    @Mock private CategoriaRepository categoriaRepository;
    @Mock private SubcategoriaRepository subcategoriaRepository;
    @Mock private TipoAtividadeRepository tipoAtividadeRepository;
    @Mock private UnidadeTipoAtividadeRepository unidadeRepository;
    @Mock private BaremaCategoriaRepository baremaCategoriaRepository;
    @Mock private BaremaSubcategoriaRepository baremaSubcategoriaRepository;
    @Mock private BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    @Mock private BaremaVersaoService versaoService;

    @InjectMocks
    private BaremaConfiguracaoServiceImpl servico;

    private Barema barema;
    private Categoria ensino;
    private final UUID coordenadorId = UUID.randomUUID();

    @BeforeEach
    void preparar() {
        barema = barema(200, 3);
        ensino = categoria("Ensino");
        when(baremaRepository.findById(barema.getId())).thenReturn(Optional.of(barema));
    }

    private SalvarConfiguracaoRequest pedido(boolean confirmado) {
        CategoriaConfigForm c = new CategoriaConfigForm();
        c.setCategoriaId(ensino.getId());
        c.setHorasMaximas(80);
        SalvarConfiguracaoRequest r = new SalvarConfiguracaoRequest();
        r.setCategorias(List.of(c));
        r.setConfirmarAlteracao(confirmado);
        return r;
    }

    @Test
    @DisplayName("barema em uso: sem confirmação, nada é apagado nem recriado")
    void semConfirmacao() {
        when(versaoService.uso(barema.getId())).thenReturn(new UsoBarema(10, 30, true, 2));

        var ex = assertThrows(NegocioException.class,
                () -> servico.salvarConfiguracao(barema.getId(), pedido(false), coordenadorId));
        assertTrue(ex.getMessage().contains("Marque a confirmação"));
        verify(baremaCategoriaRepository, never()).deleteByBaremaId(any());
        verify(versaoService, never()).registrar(any(), any(), any(), any());
    }

    @Test
    @DisplayName("com confirmação, salva e registra a versão com as regras anteriores")
    void comConfirmacao() {
        BaremaSnapshot antes = new BaremaSnapshot("PPC", (short) 2024, 200, 3, null, List.of());
        when(versaoService.uso(barema.getId())).thenReturn(new UsoBarema(10, 30, true, 2));
        when(versaoService.capturar(barema)).thenReturn(antes);
        when(categoriaRepository.findById(ensino.getId())).thenReturn(Optional.of(ensino));

        servico.salvarConfiguracao(barema.getId(), pedido(true), coordenadorId);

        verify(baremaCategoriaRepository).deleteByBaremaId(barema.getId());
        verify(baremaCategoriaRepository).save(any());
        verify(versaoService).registrar(barema, antes, BaremaConfiguracaoServiceImpl.DESCRICAO_CONFIGURACAO, coordenadorId);
    }

    @Test
    @DisplayName("teto de categoria precisa ser maior que zero")
    void tetoInvalido() {
        when(versaoService.uso(barema.getId())).thenReturn(new UsoBarema(0, 0, false, null));
        SalvarConfiguracaoRequest r = pedido(false);
        r.getCategorias().get(0).setHorasMaximas(0);

        var ex = assertThrows(NegocioException.class,
                () -> servico.salvarConfiguracao(barema.getId(), r, coordenadorId));
        assertTrue(ex.getMessage().contains("horas máximas"));
    }
}
