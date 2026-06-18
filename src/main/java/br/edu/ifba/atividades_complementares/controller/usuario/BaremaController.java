package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import br.edu.ifba.atividades_complementares.service.SubcategoriaService;
import br.edu.ifba.atividades_complementares.service.TipoAtividadeService;
import br.edu.ifba.atividades_complementares.service.UnidadeTipoAtividadeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/usuario/baremas")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class BaremaController {

    private final BaremaService baremaService;
    private final CategoriaService categoriaService;
    private final SubcategoriaService subcategoriaService;
    private final TipoAtividadeService tipoAtividadeService;
    private final UnidadeTipoAtividadeService unidadeService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("baremas", baremaService.listarTodos());
        model.addAttribute("totalCategorias", categoriaService.contar());
        model.addAttribute("totalSubcategorias", subcategoriaService.contar());
        model.addAttribute("totalTipos", tipoAtividadeService.contar());
        model.addAttribute("totalUnidades", unidadeService.contar());
        return "usuario/baremas/lista";
    }

    @GetMapping("/novo")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioNovo(Model model) {
        model.addAttribute("form", new BaremaRequest(null, null, null, null , null));
        model.addAttribute("modo", "novo");
        return "usuario/baremas/formulario";
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criar(
            @AuthenticationPrincipal UsuarioDetails details,
            @Valid @ModelAttribute("form") BaremaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "novo");
            return "usuario/baremas/formulario";
        }

        try {
            var barema = baremaService.criar(form, details.getUsuario().getId());
            redirectAttributes.addFlashAttribute("sucesso", "Barema criado! Configure as categorias e tipos de atividade abaixo.");
            return "redirect:/usuario/baremas/" + barema.id() + "/configurar";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "novo");
            return "usuario/baremas/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioEditar(@PathVariable UUID id, Model model) {
        var barema = baremaService.buscarPorId(id);
        model.addAttribute("form", new BaremaRequest(barema.nome(), barema.anoPpc(), barema.horasTotaisExigidas(), barema.minimoCategorias(), barema.codImportacao()));
        model.addAttribute("modo", "editar");
        model.addAttribute("baremaId", id);
        return "usuario/baremas/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") BaremaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "editar");
            model.addAttribute("baremaId", id);
            return "usuario/baremas/formulario";
        }

        try {
            baremaService.atualizar(id, form);
            redirectAttributes.addFlashAttribute("sucesso", "Barema atualizado com sucesso!");
            return "redirect:/usuario/baremas";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "editar");
            model.addAttribute("baremaId", id);
            return "usuario/baremas/formulario";
        }
    }

    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            baremaService.excluir(id);
            redirectAttributes.addFlashAttribute("sucesso", "Barema excluído com sucesso!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas";
    }
}
