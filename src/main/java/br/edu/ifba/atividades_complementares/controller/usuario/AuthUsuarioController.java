package br.edu.ifba.atividades_complementares.controller.usuario;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class AuthUsuarioController {

    private final BloqueioLoginService bloqueioLoginService;

    @GetMapping("/login/usuario")
    public String exibirLoginUsuario(Model model) {
        // Usado pela mensagem de acesso bloqueado (RF03)
        model.addAttribute("minutosBloqueio", bloqueioLoginService.duracaoBloqueioMinutos());
        return "auth/login-usuario";
    }
}
