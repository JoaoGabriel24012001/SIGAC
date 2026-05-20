package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.request.*;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.*;
import br.edu.ifba.atividades_complementares.repository.*;
import br.edu.ifba.atividades_complementares.service.BaremaConfiguracaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BaremaConfiguracaoServiceImpl implements BaremaConfiguracaoService {

    private final BaremaRepository baremaRepository;
    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;
    private final TipoAtividadeRepository tipoAtividadeRepository;
    private final UnidadeTipoAtividadeRepository unidadeRepository;
    private final BaremaCategoriaRepository baremaCategoriaRepository;
    private final BaremaSubcategoriaRepository baremaSubcategoriaRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;

    // ────────────────────────────────────────────────────────────────────────
    // Categorias
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void salvarVinculosCategorias(UUID baremaId, SalvarVinculosCategoriasRequest request) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));

        for (VinculoCategoriaForm v : request.getVinculos()) {
            if (v.getCategoriaId() == null) continue;

            if (v.isSelecionada()) {
                if (v.getHorasMaximas() == null || v.getHorasMaximas() <= 0) {
                    throw new NegocioException(
                            "Informe as horas máximas para todas as categorias selecionadas."
                    );
                }

                Categoria categoria = categoriaRepository.findById(v.getCategoriaId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Categoria", v.getCategoriaId().toString()));

                BaremaCategoriaId id = new BaremaCategoriaId(baremaId, v.getCategoriaId());

                BaremaCategoria vinculo = baremaCategoriaRepository.findById(id)
                        .orElseGet(() -> BaremaCategoria.builder()
                                .id(id)
                                .barema(barema)
                                .categoria(categoria)
                                .build());

                vinculo.setHorasMaximas(v.getHorasMaximas());
                baremaCategoriaRepository.save(vinculo);
            } else {
                // Desmarcada → remove vínculo se existir
                baremaCategoriaRepository.deleteByBaremaIdAndCategoriaId(baremaId, v.getCategoriaId());

                // Cascata: ao desmarcar uma categoria, removemos também suas
                // subcategorias e tipos vinculados a este barema, pois ficariam órfãos
                desvincularDescendentes(baremaId, v.getCategoriaId());
            }
        }
    }

    /**
     * Quando uma categoria é desmarcada do barema, remove em cascata
     * todas as subcategorias filhas e tipos vinculados àquela categoria
     * (ou às subcategorias filhas) dentro deste barema.
     */
    private void desvincularDescendentes(UUID baremaId, UUID categoriaId) {
        // 1. Remove vínculos de tipos diretos da categoria
        var tiposDaCategoria = tipoAtividadeRepository.findByCategoriaIdOrderByDescricaoAsc(categoriaId);
        for (var tipo : tiposDaCategoria) {
            baremaTipoAtividadeRepository.deleteByBaremaIdAndTipoAtividadeId(baremaId, tipo.getId());
        }

        // 2. Para cada subcategoria filha, remove os tipos e o vínculo da própria subcategoria
        var subcategorias = subcategoriaRepository.findByCategoriaIdOrderByNomeAsc(categoriaId);
        for (var sub : subcategorias) {
            var tiposDaSub = tipoAtividadeRepository.findBySubcategoriaIdOrderByDescricaoAsc(sub.getId());
            for (var tipo : tiposDaSub) {
                baremaTipoAtividadeRepository.deleteByBaremaIdAndTipoAtividadeId(baremaId, tipo.getId());
            }
            baremaSubcategoriaRepository.deleteByBaremaIdAndSubcategoriaId(baremaId, sub.getId());
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Subcategorias
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void salvarVinculosSubcategorias(UUID baremaId, SalvarVinculosSubcategoriasRequest request) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));

        // Conjunto de categorias já vinculadas ao barema (para validar hierarquia)
        var categoriasVinculadas = baremaCategoriaRepository.findByBaremaId(baremaId)
                .stream()
                .map(bc -> bc.getCategoria().getId())
                .toList();

        for (VinculoSubcategoriaForm v : request.getVinculos()) {
            if (v.getSubcategoriaId() == null) continue;

            if (v.isSelecionada()) {
                if (v.getHorasMaximas() == null || v.getHorasMaximas() <= 0) {
                    throw new NegocioException(
                            "Informe as horas máximas para todas as subcategorias selecionadas."
                    );
                }

                Subcategoria sub = subcategoriaRepository.findById(v.getSubcategoriaId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Subcategoria", v.getSubcategoriaId().toString()));

                // Regra: só pode vincular subcategoria se a categoria pai estiver vinculada
                if (!categoriasVinculadas.contains(sub.getCategoria().getId())) {
                    throw new NegocioException(
                            "Para vincular a subcategoria \"" + sub.getNome() +
                            "\", a categoria \"" + sub.getCategoria().getNome() +
                            "\" deve estar vinculada ao barema primeiro."
                    );
                }

                BaremaSubcategoriaId id = new BaremaSubcategoriaId(baremaId, v.getSubcategoriaId());

                BaremaSubcategoria vinculo = baremaSubcategoriaRepository.findById(id)
                        .orElseGet(() -> BaremaSubcategoria.builder()
                                .id(id)
                                .barema(barema)
                                .subcategoria(sub)
                                .build());

                vinculo.setHorasMaximas(v.getHorasMaximas());
                baremaSubcategoriaRepository.save(vinculo);
            } else {
                baremaSubcategoriaRepository.deleteByBaremaIdAndSubcategoriaId(baremaId, v.getSubcategoriaId());

                // Cascata: remove tipos vinculados a esta subcategoria neste barema
                var tipos = tipoAtividadeRepository.findBySubcategoriaIdOrderByDescricaoAsc(v.getSubcategoriaId());
                for (var tipo : tipos) {
                    baremaTipoAtividadeRepository.deleteByBaremaIdAndTipoAtividadeId(baremaId, tipo.getId());
                }
            }
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Tipos de atividade
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void salvarVinculosTipos(UUID baremaId, SalvarVinculosTiposRequest request) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));

        // Categorias e subcategorias já vinculadas ao barema
        var categoriasVinculadas = baremaCategoriaRepository.findByBaremaId(baremaId)
                .stream()
                .map(bc -> bc.getCategoria().getId())
                .toList();
        var subcategoriasVinculadas = baremaSubcategoriaRepository.findByBaremaId(baremaId)
                .stream()
                .map(bs -> bs.getSubcategoria().getId())
                .toList();

        for (VinculoTipoForm v : request.getVinculos()) {
            if (v.getTipoAtividadeId() == null) continue;

            if (v.isSelecionado()) {
                validarCamposTipo(v);

                TipoAtividade tipo = tipoAtividadeRepository.findById(v.getTipoAtividadeId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Tipo de atividade", v.getTipoAtividadeId().toString()));

                // Valida hierarquia: o pai (categoria ou subcategoria) deve estar vinculado
                if (tipo.getSubcategoria() != null) {
                    if (!subcategoriasVinculadas.contains(tipo.getSubcategoria().getId())) {
                        throw new NegocioException(
                                "Para vincular o tipo \"" + tipo.getDescricao() +
                                "\", a subcategoria \"" + tipo.getSubcategoria().getNome() +
                                "\" deve estar vinculada ao barema primeiro."
                        );
                    }
                } else if (tipo.getCategoria() != null) {
                    if (!categoriasVinculadas.contains(tipo.getCategoria().getId())) {
                        throw new NegocioException(
                                "Para vincular o tipo \"" + tipo.getDescricao() +
                                "\", a categoria \"" + tipo.getCategoria().getNome() +
                                "\" deve estar vinculada ao barema primeiro."
                        );
                    }
                }

                UnidadeTipoAtividade unidade = unidadeRepository.findById(v.getUnidadeId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Unidade", v.getUnidadeId().toString()));

                BaremaTipoAtividadeId id = new BaremaTipoAtividadeId(baremaId, v.getTipoAtividadeId());

                BaremaTipoAtividade vinculo = baremaTipoAtividadeRepository.findById(id)
                        .orElseGet(() -> BaremaTipoAtividade.builder()
                                .id(id)
                                .barema(barema)
                                .tipoAtividade(tipo)
                                .build());

                vinculo.setUnidade(unidade);
                vinculo.setValorPorRegistro(v.getValorPorRegistro());
                vinculo.setMaximoTotal(v.getMaximoTotal());
                vinculo.setMaxUtilizacoes(v.getMaxUtilizacoes());

                baremaTipoAtividadeRepository.save(vinculo);
            } else {
                baremaTipoAtividadeRepository.deleteByBaremaIdAndTipoAtividadeId(
                        baremaId, v.getTipoAtividadeId());
            }
        }
    }

    private void validarCamposTipo(VinculoTipoForm v) {
        if (v.getUnidadeId() == null) {
            throw new NegocioException("Selecione a unidade de medida para todos os tipos selecionados.");
        }
        if (v.getValorPorRegistro() == null || v.getValorPorRegistro() <= 0) {
            throw new NegocioException("Informe o valor por registro (> 0) para todos os tipos selecionados.");
        }
        if (v.getMaximoTotal() == null || v.getMaximoTotal() <= 0) {
            throw new NegocioException("Informe o máximo total (> 0) para todos os tipos selecionados.");
        }
        if (v.getMaxUtilizacoes() == null || v.getMaxUtilizacoes() <= 0) {
            throw new NegocioException("Informe o máximo de utilizações (> 0) para todos os tipos selecionados.");
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Consultas
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<BaremaCategoria> listarVinculosCategorias(UUID baremaId) {
        return baremaCategoriaRepository.findByBaremaId(baremaId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BaremaSubcategoria> listarVinculosSubcategorias(UUID baremaId) {
        return baremaSubcategoriaRepository.findByBaremaId(baremaId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BaremaTipoAtividade> listarVinculosTipos(UUID baremaId) {
        return baremaTipoAtividadeRepository.findByBaremaId(baremaId);
    }
}
