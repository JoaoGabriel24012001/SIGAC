package br.edu.ifba.atividades_complementares.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.edu.ifba.atividades_complementares.service.VerificacaoParecerService;
import lombok.RequiredArgsConstructor;

/**
 * Conferência pública de parecer, aberta a quem tiver o documento em mãos.
 *
 * As rotas são públicas — ver o ajuste indicado para o SecurityConfig.
 */
@Controller
@RequiredArgsConstructor
public class VerificacaoParecerController {

    private final VerificacaoParecerService verificacaoService;

    @GetMapping("/verificar-parecer")
    public String exibirFormulario(
            @RequestParam(value = "codigo", required = false) String codigo,
            Model model) {
        model.addAttribute("codigo", codigo);
        model.addAttribute("verificado", false);
        return "publico/verificar-parecer";
    }

    @PostMapping("/verificar-parecer")
    public String verificar(
            @RequestParam("codigo") String codigo,
            @RequestParam("dataEmissao")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataEmissao,
            Model model) {

        var parecer = verificacaoService.verificar(codigo, dataEmissao);

        model.addAttribute("codigo", codigo);
        model.addAttribute("dataEmissao", dataEmissao);
        model.addAttribute("verificado", true);
        parecer.ifPresent(p -> model.addAttribute("parecer", p));

        return "publico/verificar-parecer";
    }

    /**
     * Reimpressão do documento conferido.
     *
     * Os parâmetros são exigidos de novo: sem eles, a URL sozinha não abre
     * o parecer de ninguém.
     */
    @GetMapping("/verificar-parecer/imprimir")
    public String imprimir(
            @RequestParam("codigo") String codigo,
            @RequestParam("dataEmissao")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataEmissao,
            Model model) {

        var parecer = verificacaoService.verificar(codigo, dataEmissao);
        if (parecer.isEmpty()) {
            return "redirect:/verificar-parecer?codigo=" + codigo;
        }

        model.addAttribute("parecer", parecer.get());
        model.addAttribute("publico", true);   // esconde o botão de voltar interno
        return "usuario/submissoes/parecer";
    }
}
