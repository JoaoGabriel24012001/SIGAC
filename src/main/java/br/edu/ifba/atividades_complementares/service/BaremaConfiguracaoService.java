package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaConfigForm;
import br.edu.ifba.atividades_complementares.dto.request.SalvarConfiguracaoRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosCategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosSubcategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosTiposRequest;
import br.edu.ifba.atividades_complementares.dto.request.TipoConfigForm;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaSubcategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;

public interface BaremaConfiguracaoService {

    // ── Configuração única (tela de configurar barema) ──────────────────────

    /** Salva categorias e tipos de uma vez; as subcategorias derivam dos tipos. */
    void salvarConfiguracao(UUID baremaId, SalvarConfiguracaoRequest request);

    /** Categorias já configuradas no barema (para pré-preencher a tela). */
    List<CategoriaConfigForm> obterConfigCategorias(UUID baremaId);

    /** Tipos já configurados no barema (para pré-preencher a tela). */
    List<TipoConfigForm> obterConfigTipos(UUID baremaId);

    // ── Vínculos individuais (fluxo anterior, mantido) ──────────────────────

    void salvarVinculosCategorias(UUID baremaId, SalvarVinculosCategoriasRequest request);

    void salvarVinculosSubcategorias(UUID baremaId, SalvarVinculosSubcategoriasRequest request);

    void salvarVinculosTipos(UUID baremaId, SalvarVinculosTiposRequest request);

    List<BaremaCategoria> listarVinculosCategorias(UUID baremaId);

    List<BaremaSubcategoria> listarVinculosSubcategorias(UUID baremaId);

    List<BaremaTipoAtividade> listarVinculosTipos(UUID baremaId);
}
