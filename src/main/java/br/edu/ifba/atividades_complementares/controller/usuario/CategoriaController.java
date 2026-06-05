package br.edu.ifba.atividades_complementares.controller.usuario;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/usuario/categorias")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("itens", categoriaService.listarTodas());
        return "usuario/categorias/lista";
    }

    @GetMapping("/novo")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioNovo(Model model) {
        model.addAttribute("form", new CategoriaRequest(null));
        model.addAttribute("modo", "novo");
        return "usuario/categorias/formulario";
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criar(
            @Valid @ModelAttribute("form") CategoriaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "novo");
            return "usuario/categorias/formulario";
        }
        try {
            categoriaService.criar(form);
            ra.addFlashAttribute("sucesso", "Categoria criada com sucesso!");
            return "redirect:/usuario/categorias";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "novo");
            return "usuario/categorias/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioEditar(@PathVariable UUID id, Model model) {
        var c = categoriaService.buscarPorId(id);
        model.addAttribute("form", new CategoriaRequest(c.nome()));
        model.addAttribute("modo", "editar");
        model.addAttribute("itemId", id);
        return "usuario/categorias/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") CategoriaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/categorias/formulario";
        }
        try {
            categoriaService.atualizar(id, form);
            ra.addFlashAttribute("sucesso", "Categoria atualizada com sucesso!");
            return "redirect:/usuario/categorias";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/categorias/formulario";
        }
    }

    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes ra) {
        try {
            categoriaService.excluir(id);
            ra.addFlashAttribute("sucesso", "Categoria excluída com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/categorias";
    }
}
