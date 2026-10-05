package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import tools.jackson.databind.json.JsonMapper;

import br.edu.ifba.atividades_complementares.dto.request.AnaliseAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.request.CorrecaoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.SubmissaoResponse;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import br.edu.ifba.atividades_complementares.repository.ComprovanteRepository;
import br.edu.ifba.atividades_complementares.repository.SubmissaoRepository;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import br.edu.ifba.atividades_complementares.service.AvaliacaoService;
import lombok.RequiredArgsConstructor;

/**
 * Relação, análise e parecer das submissões.
 *
 * A triagem dos comprovantes (pré-análise e conferência) fica no
 * ConferenciaController, sob /triagem.
 */
@Controller
@RequestMapping("/usuario/submissoes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR', 'CONFERENTE')")
public class SubmissaoController {

    private final SubmissaoRepository submissaoRepository;
    private final AvaliacaoService avaliacaoService;
    private final ComprovanteRepository comprovanteRepository;
    private final ArmazenamentoArquivoService armazenamento;

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    /** Etapas que ainda demandam ação da equipe. */
    private static final List<StatusSubmissao> EM_ABERTO = List.of(
            StatusSubmissao.PRE_ANALISE,
            StatusSubmissao.EM_CONFERENCIA,
            StatusSubmissao.EM_ANALISE);

    // ── Relação ─────────────────────────────────────────────────────────

    @GetMapping
    public String listar(
            @AuthenticationPrincipal UsuarioDetails details,
            @RequestParam(value = "status", required = false) String status,
            Model model
    ) {
        // O conferente atua apenas na etapa de conferência; as demais
        // submissões não lhe dizem respeito e não aparecem.
        boolean somenteConferencia =
                details.getUsuario().getPerfil() == PerfilUsuario.CONFERENTE;

        StatusSubmissao filtro = null;
        if (somenteConferencia) {
            filtro = StatusSubmissao.EM_CONFERENCIA;
        } else if (status != null && !status.isBlank()) {
            try {
                filtro = StatusSubmissao.valueOf(status);
            } catch (IllegalArgumentException ignorado) {
                // filtro inválido na URL: trata como "todas"
            }
        }

        List<SubmissaoResponse> submissoes = submissaoRepository.listarParaAnalise(filtro)
                .stream()
                .map(SubmissaoResponse::de)
                .toList();

        model.addAttribute("submissoes", submissoes);
        model.addAttribute("statusSelecionado", filtro != null ? filtro.name() : "");
        model.addAttribute("statusDisponiveis", StatusSubmissao.values());
        model.addAttribute("somenteConferencia", somenteConferencia);
        model.addAttribute("totalEmAberto", somenteConferencia
                ? submissaoRepository.countByStatusIn(List.of(StatusSubmissao.EM_CONFERENCIA))
                : submissaoRepository.countByStatusIn(EM_ABERTO));

        return "usuario/submissoes/lista";
    }

    // ── Análise ─────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public String detalhar(@AuthenticationPrincipal UsuarioDetails details,
                           @PathVariable UUID id, Model model, RedirectAttributes ra) {
        // Submissão em triagem é atendida por outra tela; redireciona para
        // ela mesmo quando se chega aqui pela URL.
        var submissao = submissaoRepository.findById(id).orElse(null);
        if (submissao != null && submissao.getStatus().isTriagem()) {
            return "redirect:/usuario/submissoes/" + id + "/triagem";
        }

        // Conferente não acompanha a análise de mérito
        if (details.getUsuario().getPerfil() == PerfilUsuario.CONFERENTE) {
            ra.addFlashAttribute("erro",
                    "Esta submissão não está em conferência.");
            return "redirect:/usuario/submissoes";
        }

        try {
            var detalhe = avaliacaoService.detalhar(id, details.getUsuario().getId());
            model.addAttribute("detalhe", detalhe);
            model.addAttribute("tiposJson",
                    toJson(avaliacaoService.tiposDoBaremaDoDiscente(id)));
            return "usuario/submissoes/detalhe";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes";
        }
    }

    @PostMapping("/{id}/analisar")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String analisar(@AuthenticationPrincipal UsuarioDetails details,
                           @PathVariable UUID id,
                           @ModelAttribute AnaliseAtividadeRequest request,
                           RedirectAttributes ra) {
        try {
            avaliacaoService.analisar(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Atividade analisada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id;
    }

    @PostMapping("/{id}/corrigir")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String corrigir(@AuthenticationPrincipal UsuarioDetails details,
                           @PathVariable UUID id,
                           @ModelAttribute CorrecaoAtividadeRequest request,
                           RedirectAttributes ra) {
        try {
            avaliacaoService.corrigir(id, request, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso",
                    "Registro corrigido. O discente verá o que havia cadastrado originalmente.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id;
    }

    // ── Assinatura e encerramento ───────────────────────────────────────

    @PostMapping("/{id}/concluir-minha-analise")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String concluirMinhaAnalise(@AuthenticationPrincipal UsuarioDetails details,
                                       @PathVariable UUID id,
                                       RedirectAttributes ra) {
        try {
            avaliacaoService.concluirMinhaAnalise(id, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso",
                    "Sua análise foi registrada.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id;
    }

    @PostMapping("/{id}/reabrir-minha-analise")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String reabrirMinhaAnalise(@AuthenticationPrincipal UsuarioDetails details,
                                      @PathVariable UUID id,
                                      RedirectAttributes ra) {
        try {
            avaliacaoService.reabrirMinhaAnalise(id, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Sua assinatura foi desfeita.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id;
    }

    /** Encerra a avaliação e emite o parecer. */
    @PostMapping("/{id}/concluir-avaliacao-final")
    @PreAuthorize("hasRole('AVALIADOR')")
    public String concluirAvaliacaoFinal(@AuthenticationPrincipal UsuarioDetails details,
                                         @PathVariable UUID id,
                                         RedirectAttributes ra) {
        try {
            avaliacaoService.concluirAvaliacaoFinal(id, details.getUsuario().getId());
            ra.addFlashAttribute("sucesso",
                    "Avaliação encerrada. O discente foi notificado.");
            return "redirect:/usuario/submissoes";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes/" + id;
        }
    }

    /** Dispensa um avaliador. O próprio avaliador ou o coordenador podem fazê-lo. */
    @PostMapping("/{id}/dispensar")
    @PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR')")
    public String dispensar(@AuthenticationPrincipal UsuarioDetails details,
                            @PathVariable UUID id,
                            @RequestParam("avaliadorId") UUID avaliadorId,
                            @RequestParam("motivo") String motivo,
                            RedirectAttributes ra) {
        try {
            avaliacaoService.dispensarAvaliador(id, avaliadorId, motivo,
                    details.getUsuario().getId());
            ra.addFlashAttribute("sucesso", "Avaliador dispensado desta análise.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/usuario/submissoes/" + id;
    }

    // ── Parecer ─────────────────────────────────────────────────────────

    @GetMapping("/{id}/parecer")
    public String parecer(@PathVariable UUID id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("parecer", avaliacaoService.gerarParecer(id));
            return "usuario/submissoes/parecer";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/submissoes/" + id;
        }
    }

    // ── Comprovante ─────────────────────────────────────────────────────

    /**
     * Abre o comprovante para a equipe institucional. A autorização vem do
     * perfil, conferido na anotação da classe.
     */
    @GetMapping("/comprovantes/{comprovanteId}")
    public ResponseEntity<Resource> baixarComprovante(@PathVariable UUID comprovanteId) {
        Comprovante comprovante = comprovanteRepository.findById(comprovanteId).orElse(null);
        if (comprovante == null) {
            return ResponseEntity.notFound().build();
        }

        Resource recurso = armazenamento.carregar(comprovante.getNomeArmazenado());
        String tipo = comprovante.getTipoConteudo() != null
                ? comprovante.getTipoConteudo()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(tipo))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + comprovante.getNomeOriginal().replace("\"", "") + "\"")
                .body(recurso);
    }

    // ────────────────────────────────────────────────────────────────────

    private String toJson(Object valor) {
        try {
            return JSON_MAPPER.writeValueAsString(valor);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Falha ao serializar os tipos de atividade: " + ex.getMessage(), ex);
        }
    }
}
