package br.edu.ifba.atividades_complementares.controller.discente;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.DiscidenteCadastroRequest;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.service.DiscenteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class AuthDiscenteController {

    private final DiscenteService discenteService;
    private final BaremaRepository baremaRepository;

    @GetMapping("/")
    public String home() {
        return "redirect:/login/discente";
    }

    @GetMapping("/login/discente")
    public String exibirLoginDiscente() {
        return "auth/login-discente";
    }

    @GetMapping("/cadastro")
    public String exibirCadastro(Model model) {
        model.addAttribute("form", new DiscidenteCadastroRequest(
                null, null, null, null, null, null, null
        ));
        model.addAttribute("baremas", baremaRepository.findAll());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String processar(
            @Valid @ModelAttribute("form") DiscidenteCadastroRequest form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (result.hasErrors()) {
            model.addAttribute("baremas", baremaRepository.findAll());
            return "auth/cadastro";
        }

        try {
            discenteService.cadastrar(form);
            redirectAttributes.addFlashAttribute("sucesso", "Cadastro realizado! Faça seu login.");
            return "redirect:/login/discente";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("baremas", baremaRepository.findAll());
            return "auth/cadastro";
        }
    }
}
