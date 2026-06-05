package br.edu.ifba.atividades_complementares.controller.usuario;

import br.edu.ifba.atividades_complementares.dto.request.SubcategoriaRequest;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import br.edu.ifba.atividades_complementares.service.SubcategoriaService;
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
@RequestMapping("/usuario/subcategorias")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class SubcategoriaController {

    private final SubcategoriaService subcategoriaService;
    private final CategoriaService categoriaService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("itens", subcategoriaService.listarTodas());
        return "usuario/subcategorias/lista";
    }

    @GetMapping("/novo")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioNovo(Model model) {
        model.addAttribute("form", new SubcategoriaRequest(null, null));
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("modo", "novo");
        return "usuario/subcategorias/formulario";
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criar(
            @Valid @ModelAttribute("form") SubcategoriaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modo", "novo");
            return "usuario/subcategorias/formulario";
        }
        try {
            subcategoriaService.criar(form);
            ra.addFlashAttribute("sucesso", "Subcategoria criada com sucesso!");
            return "redirect:/usuario/subcategorias";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modo", "novo");
            return "usuario/subcategorias/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioEditar(@PathVariable UUID id, Model model) {
        var s = subcategoriaService.buscarPorId(id);
        model.addAttribute("form", new SubcategoriaRequest(s.categoriaId(), s.nome()));
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("modo", "editar");
        model.addAttribute("itemId", id);
        return "usuario/subcategorias/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") SubcategoriaRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/subcategorias/formulario";
        }
        try {
            subcategoriaService.atualizar(id, form);
            ra.addFlashAttribute("sucesso", "Subcategoria atualizada com sucesso!");
            return "redirect:/usuario/subcategorias";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/subcategorias/formulario";
        }
    }

    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes ra) {
        try {
            subcategoriaService.excluir(id);
            ra.addFlashAttribute("sucesso", "Subcategoria excluída com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/subcategorias";
    }
}
