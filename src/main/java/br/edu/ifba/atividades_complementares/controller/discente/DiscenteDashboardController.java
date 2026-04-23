package br.edu.ifba.atividades_complementares.controller.discente;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import br.edu.ifba.atividades_complementares.security.DiscenteDetails;
import br.edu.ifba.atividades_complementares.service.DiscenteService;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/discente")
@RequiredArgsConstructor
public class DiscenteDashboardController {

    @SuppressWarnings("unused")
    private final DiscenteService usuarioService;

    @GetMapping("/dashboard")
    public String dashboard(
            @AuthenticationPrincipal DiscenteDetails details,
            Model model
    ) {
        var discente = details.getDiscente();
        model.addAttribute("discente", discente);
        model.addAttribute("barema", discente.getBarema());
        System.out.println(">>> Discente: " + discente);
        System.out.println(">>> Nome: " + (discente != null ? discente.getNome() : "NULL"));
        return "discente/dashboard";
    }
}
