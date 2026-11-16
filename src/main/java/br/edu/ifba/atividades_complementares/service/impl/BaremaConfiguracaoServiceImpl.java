package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.request.*;
import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.*;
import br.edu.ifba.atividades_complementares.repository.*;
import br.edu.ifba.atividades_complementares.service.BaremaConfiguracaoService;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BaremaConfiguracaoServiceImpl implements BaremaConfiguracaoService {

    static final String DESCRICAO_CONFIGURACAO = "Categorias e tipos de atividade alterados";

    private final BaremaRepository baremaRepository;
    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;
    private final TipoAtividadeRepository tipoAtividadeRepository;
    private final UnidadeTipoAtividadeRepository unidadeRepository;
    private final BaremaCategoriaRepository baremaCategoriaRepository;
    private final BaremaSubcategoriaRepository baremaSubcategoriaRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;
    private final BaremaVersaoService versaoService;

    // ────────────────────────────────────────────────────────────────────────
    // Configuração completa (salvamento único da tela de configurar barema)
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Salva toda a configuração do barema de uma vez (estratégia "substituir
     * tudo"): remove os vínculos atuais e recria a partir do que foi enviado.
     * As subcategorias NÃO são escolhidas — derivam dos tipos selecionados
     * (todo tipo é ligado a uma categoria OU subcategoria).
     */
    @Override
    @Transactional
    public void salvarConfiguracao(UUID baremaId, SalvarConfiguracaoRequest request, UUID usuarioId) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));

        // Barema em uso: a alteração vale para todos os discentes dele (RF12)
        UsoBarema uso = versaoService.uso(baremaId);
        if (uso.isEmUso() && !request.isConfirmarAlteracao()) {
            throw new NegocioException(BaremaServiceImpl.mensagemConfirmacao(uso));
        }
        BaremaSnapshot antes = versaoService.capturar(barema);

        // Categorias selecionadas, para validar a coerência dos tipos
        Set<UUID> categoriasSelecionadas = new HashSet<>();
        for (CategoriaConfigForm c : request.getCategorias()) {
            if (c.getCategoriaId() != null) {
                categoriasSelecionadas.add(c.getCategoriaId());
            }
        }

        // 1. Limpa a configuração atual (full replace), filhos antes dos pais
        baremaTipoAtividadeRepository.deleteByBaremaId(baremaId);
        baremaSubcategoriaRepository.deleteByBaremaId(baremaId);
        baremaCategoriaRepository.deleteByBaremaId(baremaId);
        baremaCategoriaRepository.flush();

        // 2. Categorias (com horas máximas)
        // A ordem vem da posição na lista enviada pela tela: o formulário
        // manda os itens já na sequência em que aparecem para o usuário.
        int ordemCategoria = 0;
        for (CategoriaConfigForm c : request.getCategorias()) {
            if (c.getCategoriaId() == null) continue;
            if (c.getHorasMaximas() == null || c.getHorasMaximas() <= 0) {
                throw new NegocioException(
                        "Informe as horas máximas (maiores que zero) para todas as categorias.");
            }
            Categoria categoria = categoriaRepository.findById(c.getCategoriaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Categoria", c.getCategoriaId().toString()));

            BaremaCategoria vinculo = BaremaCategoria.builder()
                    .id(new BaremaCategoriaId(baremaId, c.getCategoriaId()))
                    .barema(barema)
                    .categoria(categoria)
                    .build();
            vinculo.setHorasMaximas(c.getHorasMaximas());
            vinculo.setOrdemExibicao(++ordemCategoria);
            baremaCategoriaRepository.save(vinculo);
        }

        // 3. Tipos (com unidade, valor, usos) + derivação das subcategorias
        Set<UUID> subcategoriasDerivadas = new HashSet<>();
        // A ordem dos tipos é POR CATEGORIA: cada categoria tem sua própria
        // sequência começando em 1, como na planilha do PPC.
        Map<UUID, Integer> ordemPorCategoria = new HashMap<>();
        for (TipoConfigForm t : request.getTipos()) {
            if (t.getTipoAtividadeId() == null) continue;

            TipoAtividade tipo = tipoAtividadeRepository.findById(t.getTipoAtividadeId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Tipo de atividade", t.getTipoAtividadeId().toString()));

            if (t.getUnidadeId() == null) {
                throw new NegocioException(
                        "Selecione a unidade para o tipo \"" + tipo.getDescricao() + "\".");
            }
            if (t.getValorPorRegistro() == null || t.getValorPorRegistro() <= 0) {
                throw new NegocioException(
                        "Informe um valor por registro maior que zero para o tipo \""
                        + tipo.getDescricao() + "\".");
            }
            if (t.getMaxUtilizacoes() == null || t.getMaxUtilizacoes() <= 0) {
                throw new NegocioException(
                        "Informe o número de utilizações maior que zero para o tipo \""
                        + tipo.getDescricao() + "\".");
            }

            // A categoria do tipo (direta ou via subcategoria) deve estar selecionada
            UUID categoriaDoTipo;
            UUID subcategoriaDoTipo = null;
            if (tipo.getSubcategoria() != null) {
                subcategoriaDoTipo = tipo.getSubcategoria().getId();
                categoriaDoTipo = tipo.getSubcategoria().getCategoria().getId();
            } else {
                categoriaDoTipo = tipo.getCategoria().getId();
            }
            if (!categoriasSelecionadas.contains(categoriaDoTipo)) {
                throw new NegocioException(
                        "O tipo \"" + tipo.getDescricao() + "\" pertence a uma categoria que não "
                        + "foi adicionada ao barema. Adicione a categoria correspondente antes de salvar.");
            }

            UnidadeTipoAtividade unidade = unidadeRepository.findById(t.getUnidadeId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Unidade", t.getUnidadeId().toString()));

            int maximoTotal = t.getValorPorRegistro() * t.getMaxUtilizacoes();

            BaremaTipoAtividade vinculo = BaremaTipoAtividade.builder()
                    .id(new BaremaTipoAtividadeId(baremaId, t.getTipoAtividadeId()))
                    .barema(barema)
                    .tipoAtividade(tipo)
                    .build();
            vinculo.setUnidade(unidade);
            vinculo.setValorPorRegistro(t.getValorPorRegistro());
            vinculo.setMaximoTotal(maximoTotal);
            vinculo.setMaxUtilizacoes(t.getMaxUtilizacoes());
            int ordemNaCategoria = ordemPorCategoria.merge(categoriaDoTipo, 1, Integer::sum);
            vinculo.setOrdemExibicao(ordemNaCategoria);
            baremaTipoAtividadeRepository.save(vinculo);

            if (subcategoriaDoTipo != null) {
                subcategoriasDerivadas.add(subcategoriaDoTipo);
            }
        }

        // 4. Subcategorias derivadas dos tipos (sem horas próprias)
        for (UUID subId : subcategoriasDerivadas) {
            Subcategoria sub = subcategoriaRepository.findById(subId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Subcategoria", subId.toString()));
            BaremaSubcategoria vinculo = BaremaSubcategoria.builder()
                    .id(new BaremaSubcategoriaId(baremaId, subId))
                    .barema(barema)
                    .subcategoria(sub)
                    .build();
            // horasMaximas permanece nula (derivada)
            baremaSubcategoriaRepository.save(vinculo);
        }

        versaoService.registrar(barema, antes, DESCRICAO_CONFIGURACAO, usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaConfigForm> obterConfigCategorias(UUID baremaId) {
        List<CategoriaConfigForm> lista = new ArrayList<>();
        for (BaremaCategoria bc : baremaCategoriaRepository.findByBaremaIdOrderByOrdemExibicaoAsc(baremaId)) {
            CategoriaConfigForm f = new CategoriaConfigForm();
            f.setCategoriaId(bc.getCategoria().getId());
            f.setHorasMaximas(bc.getHorasMaximas());
            lista.add(f);
        }
        return lista;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoConfigForm> obterConfigTipos(UUID baremaId) {
        // A ordem final combina duas dimensões: a posição da categoria no
        // barema e a posição do tipo dentro dela. A ordenação é feita em
        // memória (dezenas de itens) para não depender de junção complexa.
        Map<UUID, Integer> ordemCategoria = new HashMap<>();
        for (BaremaCategoria bc : baremaCategoriaRepository.findByBaremaId(baremaId)) {
            ordemCategoria.put(bc.getCategoria().getId(),
                    bc.getOrdemExibicao() == null ? Integer.MAX_VALUE : bc.getOrdemExibicao());
        }

        List<BaremaTipoAtividade> vinculos =
                new ArrayList<>(baremaTipoAtividadeRepository.findByBaremaId(baremaId));
        vinculos.sort(java.util.Comparator
                .comparingInt((BaremaTipoAtividade bt) ->
                        ordemCategoria.getOrDefault(categoriaDe(bt.getTipoAtividade()), Integer.MAX_VALUE))
                .thenComparingInt(bt ->
                        bt.getOrdemExibicao() == null ? Integer.MAX_VALUE : bt.getOrdemExibicao()));

        List<TipoConfigForm> lista = new ArrayList<>();
        for (BaremaTipoAtividade bt : vinculos) {
            TipoConfigForm f = new TipoConfigForm();
            f.setTipoAtividadeId(bt.getTipoAtividade().getId());
            f.setUnidadeId(bt.getUnidade().getId());
            f.setValorPorRegistro(bt.getValorPorRegistro());
            f.setMaxUtilizacoes(bt.getMaxUtilizacoes());
            lista.add(f);
        }
        return lista;
    }

    /** Categoria de um tipo: direta ou herdada da subcategoria. */
    private static UUID categoriaDe(TipoAtividade tipo) {
        if (tipo.getSubcategoria() != null) {
            return tipo.getSubcategoria().getCategoria().getId();
        }
        return tipo.getCategoria() != null ? tipo.getCategoria().getId() : null;
    }

    // ────────────────────────────────────────────────────────────────────────
    // Categorias
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void salvarVinculosCategorias(UUID baremaId, SalvarVinculosCategoriasRequest request, UUID usuarioId) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));
        BaremaSnapshot antes = versaoService.capturar(barema);

        // Vínculos criados por aqui entram no fim da ordem já existente.
        int[] proximaOrdem = { maiorOrdemCategoria(baremaId) };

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
                if (vinculo.getOrdemExibicao() == null) {
                    vinculo.setOrdemExibicao(++proximaOrdem[0]);
                }
                baremaCategoriaRepository.save(vinculo);
            } else {
                // Desmarcada → remove vínculo se existir
                baremaCategoriaRepository.deleteByBaremaIdAndCategoriaId(baremaId, v.getCategoriaId());

                // Cascata: ao desmarcar uma categoria, removemos também suas
                // subcategorias e tipos vinculados a este barema, pois ficariam órfãos
                desvincularDescendentes(baremaId, v.getCategoriaId());
            }
        }

        versaoService.registrar(barema, antes, "Vínculos de categorias alterados", usuarioId);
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
    public void salvarVinculosSubcategorias(UUID baremaId, SalvarVinculosSubcategoriasRequest request, UUID usuarioId) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));
        BaremaSnapshot antes = versaoService.capturar(barema);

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

        versaoService.registrar(barema, antes, "Vínculos de subcategorias alterados", usuarioId);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Tipos de atividade
    // ────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public void salvarVinculosTipos(UUID baremaId, SalvarVinculosTiposRequest request, UUID usuarioId) {
        Barema barema = baremaRepository.findById(baremaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", baremaId.toString()));
        BaremaSnapshot antes = versaoService.capturar(barema);

        // Vínculos criados por aqui entram no fim da ordem já existente.
        int[] proximaOrdemTipo = { maiorOrdemTipo(baremaId) };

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
                if (vinculo.getOrdemExibicao() == null) {
                    vinculo.setOrdemExibicao(++proximaOrdemTipo[0]);
                }

                baremaTipoAtividadeRepository.save(vinculo);
            } else {
                baremaTipoAtividadeRepository.deleteByBaremaIdAndTipoAtividadeId(
                        baremaId, v.getTipoAtividadeId());
            }
        }

        versaoService.registrar(barema, antes, "Vínculos de tipos de atividade alterados", usuarioId);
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

    // ────────────────────────────────────────────────────────────────────────
    // Ordem de exibição
    // ────────────────────────────────────────────────────────────────────────

    /** Maior posição já usada pelas categorias do barema (0 se não houver). */
    private int maiorOrdemCategoria(UUID baremaId) {
        return baremaCategoriaRepository.findByBaremaId(baremaId).stream()
                .map(BaremaCategoria::getOrdemExibicao)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
    }

    /** Maior posição já usada pelos tipos do barema (0 se não houver). */
    private int maiorOrdemTipo(UUID baremaId) {
        return baremaTipoAtividadeRepository.findByBaremaId(baremaId).stream()
                .map(BaremaTipoAtividade::getOrdemExibicao)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
    }
}
