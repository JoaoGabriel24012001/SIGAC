package br.edu.ifba.atividades_complementares.controller.usuario;

import br.edu.ifba.atividades_complementares.dto.request.TipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import br.edu.ifba.atividades_complementares.service.SubcategoriaService;
import br.edu.ifba.atividades_complementares.service.TipoAtividadeService;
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
@RequestMapping("/usuario/tipos-atividade")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class TipoAtividadeController {

    private final TipoAtividadeService tipoAtividadeService;
    private final CategoriaService categoriaService;
    private final SubcategoriaService subcategoriaService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("itens", tipoAtividadeService.listarTodos());
        return "usuario/tipos/lista";
    }

    @GetMapping("/novo")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioNovo(Model model) {
        model.addAttribute("form", new TipoAtividadeRequest(null, null, null));
        carregarOpcoes(model);
        model.addAttribute("modo", "novo");
        return "usuario/tipos/formulario";
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criar(
            @Valid @ModelAttribute("form") TipoAtividadeRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            carregarOpcoes(model);
            model.addAttribute("modo", "novo");
            return "usuario/tipos/formulario";
        }
        try {
            tipoAtividadeService.criar(form);
            ra.addFlashAttribute("sucesso", "Tipo de atividade criado com sucesso!");
            return "redirect:/usuario/tipos-atividade";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarOpcoes(model);
            model.addAttribute("modo", "novo");
            return "usuario/tipos/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioEditar(@PathVariable UUID id, Model model) {
        var t = tipoAtividadeService.buscarPorId(id);
        model.addAttribute("form", new TipoAtividadeRequest(t.categoriaId(), t.subcategoriaId(), t.descricao()));
        carregarOpcoes(model);
        model.addAttribute("modo", "editar");
        model.addAttribute("itemId", id);
        return "usuario/tipos/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") TipoAtividadeRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            carregarOpcoes(model);
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/tipos/formulario";
        }
        try {
            tipoAtividadeService.atualizar(id, form);
            ra.addFlashAttribute("sucesso", "Tipo de atividade atualizado com sucesso!");
            return "redirect:/usuario/tipos-atividade";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarOpcoes(model);
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/tipos/formulario";
        }
    }

    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes ra) {
        try {
            tipoAtividadeService.excluir(id);
            ra.addFlashAttribute("sucesso", "Tipo de atividade excluído com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/tipos-atividade";
    }

    private void carregarOpcoes(Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("subcategorias", subcategoriaService.listarTodas());
    }
}
