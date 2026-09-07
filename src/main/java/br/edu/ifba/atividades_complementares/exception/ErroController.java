package br.edu.ifba.atividades_complementares.exception;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/erro")
public class ErroController {

    @GetMapping("/acesso-negado")
    public String acessoNegado() {
        return "error/acesso-negado";
    }
}
