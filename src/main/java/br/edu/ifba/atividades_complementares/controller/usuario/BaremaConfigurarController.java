package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarConfiguracaoRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosCategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosSubcategoriasRequest;
import br.edu.ifba.atividades_complementares.dto.request.SalvarVinculosTiposRequest;
import br.edu.ifba.atividades_complementares.dto.request.SubcategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.request.TipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.request.UnidadeTipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaSubcategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.BaremaConfiguracaoService;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import br.edu.ifba.atividades_complementares.service.SubcategoriaService;
import br.edu.ifba.atividades_complementares.service.TipoAtividadeService;
import br.edu.ifba.atividades_complementares.service.UnidadeTipoAtividadeService;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Controller
@RequestMapping("/usuario/baremas/{id}/configurar")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class BaremaConfigurarController {

    private final BaremaService baremaService;
    private final CategoriaService categoriaService;
    private final SubcategoriaService subcategoriaService;
    private final TipoAtividadeService tipoAtividadeService;
    private final UnidadeTipoAtividadeService unidadeTipoAtividadeService;
    private final BaremaConfiguracaoService configuracaoService;

    // Jackson 3 (tools.jackson) — serializador para os dados da tela.
    // Instanciado localmente para não depender do bean auto-configurado.
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    @GetMapping
    public String exibir(@PathVariable UUID id, Model model) {
        model.addAttribute("barema", baremaService.buscarPorId(id));
        // Discentes vinculados e versão atual: alerta e confirmação antes de alterar (RF12)
        model.addAttribute("uso", baremaService.uso(id));

        var categorias = categoriaService.listarTodas();
        var subcategorias = subcategoriaService.listarTodas();
        var tipos = tipoAtividadeService.listarTodos();
        var unidades = unidadeTipoAtividadeService.listarTodas();

        model.addAttribute("categorias", categorias);
        model.addAttribute("subcategorias", subcategorias);
        model.addAttribute("tipos", tipos);
        model.addAttribute("unidades", unidades);

        // Vínculos existentes em mapas para fácil consulta no Thymeleaf
        Map<UUID, BaremaCategoria> mapCategorias = new HashMap<>();
        for (var vc : configuracaoService.listarVinculosCategorias(id)) {
            mapCategorias.put(vc.getCategoria().getId(), vc);
        }
        Map<UUID, BaremaSubcategoria> mapSubcategorias = new HashMap<>();
        for (var vs : configuracaoService.listarVinculosSubcategorias(id)) {
            mapSubcategorias.put(vs.getSubcategoria().getId(), vs);
        }
        Map<UUID, BaremaTipoAtividade> mapTipos = new HashMap<>();
        for (var vt : configuracaoService.listarVinculosTipos(id)) {
            mapTipos.put(vt.getTipoAtividade().getId(), vt);
        }
        model.addAttribute("vinculosCategorias", mapCategorias);
        model.addAttribute("vinculosSubcategorias", mapSubcategorias);
        model.addAttribute("vinculosTipos", mapTipos);

        // Dados para o JavaScript da tela, já serializados como JSON pelo
        // Jackson (comportamento determinístico; o th:inline de objetos
        // complexos fica fora do caminho).
        model.addAttribute("categoriasJson", toJson(categorias));
        model.addAttribute("subcategoriasJson", toJson(subcategorias));
        model.addAttribute("tiposJson", toJson(tipos));
        model.addAttribute("unidadesJson", toJson(unidades));
        model.addAttribute("categoriasVinculadasJson",
                toJson(configuracaoService.obterConfigCategorias(id)));
        model.addAttribute("tiposVinculadosJson",
                toJson(configuracaoService.obterConfigTipos(id)));

        return "usuario/baremas/configurar";
    }

    // ── Salvamento único da configuração (categorias + tipos) ──────────────

    @PostMapping("/salvar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String salvarConfiguracao(
            @AuthenticationPrincipal UsuarioDetails details,
            @PathVariable UUID id,
            @ModelAttribute SalvarConfiguracaoRequest request,
            RedirectAttributes ra
    ) {
        try {
            configuracaoService.salvarConfiguracao(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Configuração do barema salva com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    // ── Vínculos com o barema ──────────────────────────────────────────────

    @PostMapping("/vinculos/categorias")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String salvarVinculosCategorias(
            @AuthenticationPrincipal UsuarioDetails details,
            @PathVariable UUID id,
            @ModelAttribute SalvarVinculosCategoriasRequest request,
            RedirectAttributes ra
    ) {
        try {
            configuracaoService.salvarVinculosCategorias(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Vínculos de categorias salvos com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/vinculos/subcategorias")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String salvarVinculosSubcategorias(
            @AuthenticationPrincipal UsuarioDetails details,
            @PathVariable UUID id,
            @ModelAttribute SalvarVinculosSubcategoriasRequest request,
            RedirectAttributes ra
    ) {
        try {
            configuracaoService.salvarVinculosSubcategorias(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Vínculos de subcategorias salvos com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/vinculos/tipos")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String salvarVinculosTipos(
            @AuthenticationPrincipal UsuarioDetails details,
            @PathVariable UUID id,
            @ModelAttribute SalvarVinculosTiposRequest request,
            RedirectAttributes ra
    ) {
        try {
            configuracaoService.salvarVinculosTipos(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Vínculos de tipos de atividade salvos com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    // ── Categorias (CRUD global) ──────────────────────────────────────────

    @PostMapping("/categorias")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criarCategoria(
            @PathVariable UUID id,
            @ModelAttribute CategoriaRequest form,
            RedirectAttributes ra
    ) {
        try {
            categoriaService.criar(form);
            ra.addFlashAttribute("sucesso", "Categoria criada com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/categorias/{catId}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluirCategoria(
            @PathVariable UUID id,
            @PathVariable UUID catId,
            RedirectAttributes ra
    ) {
        try {
            categoriaService.excluir(catId);
            ra.addFlashAttribute("sucesso", "Categoria removida.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    // ── Subcategorias (CRUD global) ───────────────────────────────────────

    @PostMapping("/subcategorias")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criarSubcategoria(
            @PathVariable UUID id,
            @ModelAttribute SubcategoriaRequest form,
            RedirectAttributes ra
    ) {
        try {
            subcategoriaService.criar(form);
            ra.addFlashAttribute("sucesso", "Subcategoria criada com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/subcategorias/{subId}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluirSubcategoria(
            @PathVariable UUID id,
            @PathVariable UUID subId,
            RedirectAttributes ra
    ) {
        try {
            subcategoriaService.excluir(subId);
            ra.addFlashAttribute("sucesso", "Subcategoria removida.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    // ── Tipos de Atividade (CRUD global) ──────────────────────────────────

    @PostMapping("/tipos")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criarTipo(
            @PathVariable UUID id,
            @ModelAttribute TipoAtividadeRequest form,
            RedirectAttributes ra
    ) {
        try {
            tipoAtividadeService.criar(form);
            ra.addFlashAttribute("sucesso", "Tipo de atividade criado com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/tipos/{tipoId}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluirTipo(
            @PathVariable UUID id,
            @PathVariable UUID tipoId,
            RedirectAttributes ra
    ) {
        try {
            tipoAtividadeService.excluir(tipoId);
            ra.addFlashAttribute("sucesso", "Tipo de atividade removido.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    // ── Unidades (CRUD global) ────────────────────────────────────────────

    @PostMapping("/unidades")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criarUnidade(
            @PathVariable UUID id,
            @ModelAttribute UnidadeTipoAtividadeRequest form,
            RedirectAttributes ra
    ) {
        try {
            unidadeTipoAtividadeService.criar(form);
            ra.addFlashAttribute("sucesso", "Unidade criada com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    @PostMapping("/unidades/{unidadeId}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluirUnidade(
            @PathVariable UUID id,
            @PathVariable UUID unidadeId,
            RedirectAttributes ra
    ) {
        try {
            unidadeTipoAtividadeService.excluir(unidadeId);
            ra.addFlashAttribute("sucesso", "Unidade removida.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas/" + id + "/configurar";
    }

    /** Serializa para JSON usando o Jackson 3 (tools.jackson). */
    private String toJson(Object valor) {
        try {
            return JSON_MAPPER.writeValueAsString(valor);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Falha ao serializar dados da tela de configuração: " + ex.getMessage(), ex);
        }
    }
}
