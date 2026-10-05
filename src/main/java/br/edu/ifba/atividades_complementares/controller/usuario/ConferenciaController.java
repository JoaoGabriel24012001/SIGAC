package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.model.enums.AcaoComprovante;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.ConferenciaService;
import lombok.RequiredArgsConstructor;

/**
 * Triagem dos comprovantes: pré-análise e conferência.
 *
 * A mesma tela atende as duas etapas, mudando as ações disponíveis. A
 * autorização é conferida por método: avaliador na pré-análise, conferente
 * na conferência.
 */
@Controller
@RequestMapping("/usuario/submissoes/{id}/triagem")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class ConferenciaController {

    private final ConferenciaService conferenciaService;

    @GetMapping
    public String detalhar(@AuthenticationPrincipal UsuarioDetails details,
                           @PathVariable UUID id, Model model, RedirectAttributes ra) {
        try {
            var triagem = conferenciaService.detalhar(id);

            // A pré-análise é do avaliador; a conferência, do conferente.
            boolean conferente =
                    details.getUsuario().getPerfil() == PerfilUsuario.CONFERENTE;
            if (conferente && !triagem.isConferencia()) {
                ra.addFlashAttribute("erro",
                        "Esta submissão ainda não chegou à etapa de conferência.");
                return "redirect:/usuario/submissoes";
            }

            model.addAttribute("triagem", triagem);
            return "usuario/submissoes/triagem";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes";
        }
    }

    /**
     * Registra a decisão sobre um comprovante.
     *
     * O serviço confere se a ação cabe na etapa corrente, de modo que um
     * avaliador não rejeita e um conferente não encaminha.
     */
    @PostMapping("/comprovantes/{comprovanteId}")
    @PreAuthorize("hasAnyRole('AVALIADOR', 'CONFERENTE')")
    public String decidir(@AuthenticationPrincipal UsuarioDetails details,
                          @PathVariable UUID id,
                          @PathVariable UUID comprovanteId,
                          @RequestParam("acao") AcaoComprovante acao,
                          @RequestParam(value = "observacao", required = false) String observacao,
                          RedirectAttributes ra) {
        try {
            conferenciaService.decidirComprovante(id, comprovanteId, acao, observacao,
                    details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Comprovante avaliado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id + "/triagem";
    }

    @PostMapping("/concluir-pre-analise")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String concluirPreAnalise(@AuthenticationPrincipal UsuarioDetails details,
                                     @PathVariable UUID id,
                                     RedirectAttributes ra) {
        try {
            conferenciaService.concluirPreAnalise(id, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso",
                    "Pré-análise concluída. A submissão seguiu para a próxima etapa.");
            return "redirect:/usuario/submissoes";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes/" + id + "/triagem";
        }
    }

    @PostMapping("/concluir-conferencia")
    @PreAuthorize("hasRole('CONFERENTE')")
    public String concluirConferencia(@AuthenticationPrincipal UsuarioDetails details,
                                      @PathVariable UUID id,
                                      RedirectAttributes ra) {
        try {
            conferenciaService.concluirConferencia(id, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso",
                    "Conferência concluída. A submissão seguiu para a próxima etapa.");
            return "redirect:/usuario/submissoes";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes/" + id + "/triagem";
        }
    }

    /**
     * Remove um comprovante. Disponível a avaliadores e conferentes durante
     * a triagem e a análise.
     */
    @PostMapping("/comprovantes/{comprovanteId}/remover")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
    public String remover(@AuthenticationPrincipal UsuarioDetails details,
                          @PathVariable UUID id,
                          @PathVariable UUID comprovanteId,
                          @RequestParam(value = "voltarPara", required = false) String voltarPara,
                          RedirectAttributes ra) {
        try {
            conferenciaService.removerComprovante(id, comprovanteId,
                    details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Comprovante removido.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "analise".equals(voltarPara)
                ? "redirect:/usuario/submissoes/" + id
                : "redirect:/usuario/submissoes/" + id + "/triagem";
    }
}
