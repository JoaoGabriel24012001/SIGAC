package br.edu.ifba.atividades_complementares.controller.usuario;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.edu.ifba.atividades_complementares.service.DiscenteService;
import lombok.RequiredArgsConstructor;

/**
 * Listagem e consulta de discentes pela equipe institucional.
 * A importação de planilha fica em ImportacaoDiscentesController,
 * que compartilha o mesmo path base (/usuario/discentes/importar).
 */
@Controller
@RequestMapping("/usuario/discentes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class DiscenteGestaoController {

    private final DiscenteService discenteService;

    @GetMapping
    public String listar(
            @RequestParam(value = "q", required = false) String q,
            Model model
    ) {
        model.addAttribute("discentes", discenteService.listar(q));
        model.addAttribute("termo", q);
        return "usuario/discentes/lista";
    }
}
