package br.edu.ifba.atividades_complementares.controller.usuario;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthUsuarioController {

    @GetMapping("/login/usuario")
    public String exibirLoginUsuario() {
        return "auth/login-usuario";
    }
}
