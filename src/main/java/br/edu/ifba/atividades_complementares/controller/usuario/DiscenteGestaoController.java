package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import br.edu.ifba.atividades_complementares.dto.response.DiscenteResponse;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import br.edu.ifba.atividades_complementares.service.DiscenteService;
import lombok.RequiredArgsConstructor;

/**
 * Listagem e gestão de discentes pela equipe institucional.
 * A importação de planilha fica em ImportacaoDiscentesController,
 * que compartilha o mesmo path base (/usuario/discentes/importar).
 */
@Controller
@RequestMapping("/usuario/discentes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class DiscenteGestaoController {

    private final DiscenteService discenteService;
    private final BaremaService baremaService;
    private final BloqueioLoginService bloqueioLoginService;

    @GetMapping
    public String listar(
            @RequestParam(value = "q", required = false) String q,
            Model model
    ) {
        model.addAttribute("discentes", discenteService.listar(q));
        model.addAttribute("baremas", baremaService.listarTodos());
        model.addAttribute("bloqueados", bloqueioLoginService.identificadoresBloqueados(TipoConta.DISCENTE));
        model.addAttribute("termo", q);
        return "usuario/discentes/lista";
    }

    /**
     * Define ou remove o barema de um discente. Enviar o campo vazio remove
     * o vínculo. Restrito ao Coordenador — a anotação no método prevalece
     * sobre a da classe.
     */
    @PostMapping("/{id}/barema")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String alterarBarema(
            @PathVariable UUID id,
            @RequestParam(value = "baremaId", required = false) UUID baremaId,
            @RequestParam(value = "q", required = false) String q,
            RedirectAttributes ra
    ) {
        try {
            String nome = discenteService.alterarBarema(id, baremaId);
            ra.addFlashAttribute("sucesso", baremaId == null
                    ? "Barema removido de " + nome + "."
                    : "Barema atualizado para " + nome + ".");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:" + UriComponentsBuilder
                .fromPath("/usuario/discentes")
                .queryParamIfPresent("q", java.util.Optional.ofNullable(
                        (q == null || q.isBlank()) ? null : q))
                .build()
                .toUriString();
    }

    /**
     * Libera o acesso de um discente bloqueado por tentativas de login sem
     * sucesso (RF03), antes de o bloqueio vencer sozinho.
     */
    @PostMapping("/{id}/liberar-acesso")
    @PreAuthorize("hasRole('COORDENADOR')")
    public String liberarAcesso(
            @PathVariable UUID id,
            @RequestParam(value = "q", required = false) String q,
            RedirectAttributes ra
    ) {
        try {
            DiscenteResponse discente = discenteService.buscarPorId(id);
            if (bloqueioLoginService.liberar(TipoConta.DISCENTE, discente.email())) {
                ra.addFlashAttribute("sucesso", "Acesso de " + discente.nome() + " liberado.");
            } else {
                ra.addFlashAttribute("sucesso", "O acesso de " + discente.nome() + " não estava bloqueado.");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:" + UriComponentsBuilder
                .fromPath("/usuario/discentes")
                .queryParamIfPresent("q", java.util.Optional.ofNullable(
                        (q == null || q.isBlank()) ? null : q))
                .build()
                .toUriString();
    }
}
