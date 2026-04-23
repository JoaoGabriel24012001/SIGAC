package br.edu.ifba.atividades_complementares.controller.funcionario;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.UsuarioService;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/funcionario")
@RequiredArgsConstructor
public class UsuarioDashboardController {

    @SuppressWarnings("unused")
    private final UsuarioService usuarioService;

    @GetMapping("/dashboard")
    public String dashboard(
            @AuthenticationPrincipal UsuarioDetails details,
            Model model
    ) {
        var usuario = details.getUsuario();
        model.addAttribute("usuario", usuario);
        model.addAttribute("perfil", usuario.getPerfil().name());
        return "funcionario/dashboard";
    }
}
