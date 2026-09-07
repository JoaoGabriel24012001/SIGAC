package br.edu.ifba.atividades_complementares.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.service.RecuperacaoSenhaService;
import lombok.RequiredArgsConstructor;

/**
 * Recuperação de senha, aberta a discentes e usuários institucionais.
 *
 * As rotas são públicas — ver o ajuste indicado para o SecurityConfig.
 */
@Controller
@RequiredArgsConstructor
public class RecuperacaoSenhaController {

    private final RecuperacaoSenhaService recuperacaoService;

    private static final String MENSAGEM_NEUTRA =
            "Se este e-mail estiver cadastrado, enviaremos um link de redefinição "
            + "em instantes. Confira também a caixa de spam.";

    // ── Solicitar ───────────────────────────────────────────────────────

    @GetMapping("/recuperar-senha")
    public String exibirSolicitacao() {
        return "auth/recuperar-senha";
    }

    @PostMapping("/recuperar-senha")
    public String solicitar(@RequestParam("email") String email, Model model) {
        try {
            recuperacaoService.solicitar(email);
        } catch (Exception ex) {
            // Falha de envio é informada; a existência da conta continua oculta
            model.addAttribute("erro", ex.getMessage());
            return "auth/recuperar-senha";
        }
        // Mesma resposta para e-mail cadastrado ou não
        model.addAttribute("sucesso", MENSAGEM_NEUTRA);
        return "auth/recuperar-senha";
    }

    // ── Redefinir ───────────────────────────────────────────────────────

    @GetMapping("/redefinir-senha")
    public String exibirRedefinicao(@RequestParam(value = "token", required = false) String token,
                                    Model model) {
        if (!recuperacaoService.tokenValido(token)) {
            model.addAttribute("tokenInvalido", true);
        }
        model.addAttribute("token", token);
        return "auth/redefinir-senha";
    }

    @PostMapping("/redefinir-senha")
    public String redefinir(@RequestParam("token") String token,
                            @RequestParam("senha") String senha,
                            @RequestParam("confirmacaoSenha") String confirmacao,
                            Model model,
                            RedirectAttributes ra) {
        try {
            recuperacaoService.redefinir(token, senha, confirmacao);
            ra.addFlashAttribute("sucesso",
                    "Senha redefinida com sucesso. Faça login com a nova senha.");
            return "redirect:/login/discente";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("token", token);
            return "auth/redefinir-senha";
        }
    }
}
