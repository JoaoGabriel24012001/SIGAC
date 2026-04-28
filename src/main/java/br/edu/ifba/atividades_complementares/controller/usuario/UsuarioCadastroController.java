package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.UsuarioCadastroRequest;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/usuario/cadastro")
@RequiredArgsConstructor
public class UsuarioCadastroController {

    private final UsuarioService usuarioService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COORDENADOR')")
    public String exibirFormulario(
            @AuthenticationPrincipal UsuarioDetails details,
            Model model
    ) {
        var perfilLogado = details.getUsuario().getPerfil();
        model.addAttribute("form", new UsuarioCadastroRequest(
                null, null, null, null, null, null, null
        ));
        model.addAttribute("perfisDisponiveis", perfisQuePodemSerCadastrados(perfilLogado));
        return "usuario/cadastro";
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COORDENADOR')")
    public String processar(
            @AuthenticationPrincipal UsuarioDetails details,
            @Valid @ModelAttribute("form") UsuarioCadastroRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        var perfilLogado = details.getUsuario().getPerfil();

        if (result.hasErrors()) {
            model.addAttribute("perfisDisponiveis", perfisQuePodemSerCadastrados(perfilLogado));
            return "usuario/cadastro";
        }

        try {
            usuarioService.cadastrar(form, perfilLogado);
            redirectAttributes.addFlashAttribute("sucesso", "Usuário cadastrado com sucesso!");
            return "redirect:/usuario/dashboard";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("perfisDisponiveis", perfisQuePodemSerCadastrados(perfilLogado));
            return "usuario/cadastro";
        }
    }

    private List<PerfilUsuario> perfisQuePodemSerCadastrados(PerfilUsuario perfilLogado) {
        return switch (perfilLogado) {
            case SUPER_ADMIN -> List.of(PerfilUsuario.COORDENADOR);
            case COORDENADOR -> List.of(
                    PerfilUsuario.COORDENADOR,
                    PerfilUsuario.AVALIADOR,
                    PerfilUsuario.CONFERENTE
            );
            default -> List.of();
        };
    }
}
