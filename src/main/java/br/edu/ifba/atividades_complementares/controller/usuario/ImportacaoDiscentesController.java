package br.edu.ifba.atividades_complementares.controller.usuario;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.response.ResultadoImportacao;
import br.edu.ifba.atividades_complementares.service.ImportacaoDiscentesService;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/usuario/discentes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COORDENADOR')")
public class ImportacaoDiscentesController {

    private final ImportacaoDiscentesService importacaoService;

    @GetMapping("/importar")
    public String exibirTelaImportacao() {
        return "usuario/discentes/importar";
    }

    @PostMapping("/importar")
    public String processarImportacao(
            @RequestParam("arquivo") MultipartFile arquivo,
            RedirectAttributes ra,
            Model model
    ) {
        try {
            ResultadoImportacao resultado = importacaoService.importar(arquivo);
            ra.addFlashAttribute("resultado", resultado);
            return "redirect:/usuario/discentes/importar/resultado";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            return "usuario/discentes/importar";
        }
    }

    @GetMapping("/importar/resultado")
    public String exibirResultado(Model model) {
        if (!model.containsAttribute("resultado")) {
            // Sem resultado em sessão (acesso direto à URL): volta para o upload
            return "redirect:/usuario/discentes/importar";
        }
        return "usuario/discentes/resultado-importacao";
    }
}
