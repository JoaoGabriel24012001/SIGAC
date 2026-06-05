package br.edu.ifba.atividades_complementares.controller.usuario;

import br.edu.ifba.atividades_complementares.dto.request.UnidadeTipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.service.UnidadeTipoAtividadeService;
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
@RequestMapping("/usuario/unidades")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class UnidadeTipoAtividadeController {

    private final UnidadeTipoAtividadeService unidadeService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("itens", unidadeService.listarTodas());
        return "usuario/unidades/lista";
    }

    @GetMapping("/novo")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioNovo(Model model) {
        model.addAttribute("form", new UnidadeTipoAtividadeRequest(null));
        model.addAttribute("modo", "novo");
        return "usuario/unidades/formulario";
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDENADOR')")
    public String criar(
            @Valid @ModelAttribute("form") UnidadeTipoAtividadeRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "novo");
            return "usuario/unidades/formulario";
        }
        try {
            unidadeService.criar(form);
            ra.addFlashAttribute("sucesso", "Unidade criada com sucesso!");
            return "redirect:/usuario/unidades";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "novo");
            return "usuario/unidades/formulario";
        }
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String exibirFormularioEditar(@PathVariable UUID id, Model model) {
        var u = unidadeService.buscarPorId(id);
        model.addAttribute("form", new UnidadeTipoAtividadeRequest(u.descricao()));
        model.addAttribute("modo", "editar");
        model.addAttribute("itemId", id);
        return "usuario/unidades/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") UnidadeTipoAtividadeRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes ra
    ) {
        if (result.hasErrors()) {
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/unidades/formulario";
        }
        try {
            unidadeService.atualizar(id, form);
            ra.addFlashAttribute("sucesso", "Unidade atualizada com sucesso!");
            return "redirect:/usuario/unidades";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("modo", "editar");
            model.addAttribute("itemId", id);
            return "usuario/unidades/formulario";
        }
    }

    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes ra) {
        try {
            unidadeService.excluir(id);
            ra.addFlashAttribute("sucesso", "Unidade excluída com sucesso!");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/unidades";
    }
}
