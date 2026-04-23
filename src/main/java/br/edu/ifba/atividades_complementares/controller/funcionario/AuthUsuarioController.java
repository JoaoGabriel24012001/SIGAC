package br.edu.ifba.atividades_complementares.controller.funcionario;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthUsuarioController {

    @GetMapping("/login/funcionario")
    public String exibirLoginUsuario() {
        return "auth/login-funcionario";
    }
}
