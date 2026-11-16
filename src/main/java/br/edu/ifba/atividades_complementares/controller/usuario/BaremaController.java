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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.request.FiltroBarema;
import br.edu.ifba.atividades_complementares.exception.BaremaVinculadoException;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import br.edu.ifba.atividades_complementares.service.BaremaVersaoService;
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
    private final BaremaVersaoService versaoService;
    private final CategoriaService categoriaService;
    private final SubcategoriaService subcategoriaService;
    private final TipoAtividadeService tipoAtividadeService;
    private final UnidadeTipoAtividadeService unidadeService;

    /** Consulta com filtros por versão do PPC, situação e identificação (RF14). */
    @GetMapping
    public String listar(@RequestParam(value = "ano", required = false) String ano,
                         @RequestParam(value = "status", required = false) String status,
                         @RequestParam(value = "q", required = false) String q,
                         Model model) {
        FiltroBarema filtro = FiltroBarema.de(ano, status, q);
        model.addAttribute("baremas", baremaService.listar(filtro));
        model.addAttribute("filtro", filtro);
        model.addAttribute("anosPpc", baremaService.anosPpc());
        // Distingue "nenhum barema cadastrado" de "nenhum barema no filtro"
        model.addAttribute("existeBarema", filtro.isVazio()
                || !baremaService.listar(FiltroBarema.vazio()).isEmpty());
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
        prepararEdicao(model, id);
        return "usuario/baremas/formulario";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String atualizar(
            @AuthenticationPrincipal UsuarioDetails details,
            @PathVariable UUID id,
            @Valid @ModelAttribute("form") BaremaRequest form,
            BindingResult result,
            @RequestParam(value = "confirmarAlteracao", defaultValue = "false") boolean confirmarAlteracao,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (result.hasErrors()) {
            prepararEdicao(model, id);
            return "usuario/baremas/formulario";
        }

        try {
            baremaService.atualizar(id, form, details.getUsuario().getId(), confirmarAlteracao);
            redirectAttributes.addFlashAttribute("sucesso", "Barema atualizado com sucesso!");
            return "redirect:/usuario/baremas";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            prepararEdicao(model, id);
            return "usuario/baremas/formulario";
        }
    }

    /**
     * Exclusão (RF13). Barema com discentes ou atividades vinculados não é
     * excluído: a tela informa o motivo e oferece a inativação.
     */
    @PostMapping("/{id}/excluir")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String excluir(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            baremaService.excluir(id);
            redirectAttributes.addFlashAttribute("sucesso", "Barema excluído com sucesso!");
        } catch (BaremaVinculadoException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            if (ex.isAtivo()) {
                redirectAttributes.addFlashAttribute("baremaInativavelId", ex.getBaremaId());
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas";
    }

    /** Inativação (RF13): o barema deixa de ser oferecido para novos vínculos. */
    @PostMapping("/{id}/inativar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String inativar(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            String nome = baremaService.inativar(id);
            redirectAttributes.addFlashAttribute("sucesso", "Barema \"" + nome + "\" inativado. Ele continua "
                    + "valendo para quem já o utiliza, mas não é mais oferecido para novos vínculos.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas";
    }

    @PostMapping("/{id}/reativar")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String reativar(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            String nome = baremaService.reativar(id);
            redirectAttributes.addFlashAttribute("sucesso", "Barema \"" + nome + "\" reativado.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/baremas";
    }

    /** Histórico de versões do barema (RF12). */
    @GetMapping("/{id}/historico")
    public String historico(@PathVariable UUID id, Model model) {
        model.addAttribute("barema", baremaService.buscarPorId(id));
        model.addAttribute("uso", baremaService.uso(id));
        model.addAttribute("versoes", versaoService.historico(id));
        return "usuario/baremas/historico";
    }

    private void prepararEdicao(Model model, UUID id) {
        model.addAttribute("modo", "editar");
        model.addAttribute("baremaId", id);
        model.addAttribute("baremaAtivo", baremaService.buscarPorId(id).ativo());
        model.addAttribute("uso", baremaService.uso(id));
    }
}
