package br.edu.ifba.atividades_complementares.controller.discente;

import java.util.List;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.RegistroAtividadeRequest;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Comprovante;
import br.edu.ifba.atividades_complementares.repository.ComprovanteRepository;
import br.edu.ifba.atividades_complementares.security.DiscenteDetails;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import br.edu.ifba.atividades_complementares.service.AvaliacaoService;
import br.edu.ifba.atividades_complementares.service.RegistroAtividadeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Controller
@RequestMapping("/discente/atividades")
@RequiredArgsConstructor
public class RegistroAtividadeController {

    private final RegistroAtividadeService registroService;
    private final ComprovanteRepository comprovanteRepository;
    private final ArmazenamentoArquivoService armazenamento;
    private final AvaliacaoService avaliacaoService;

    // Jackson 3 (tools.jackson) — serializa os tipos para o JavaScript da tela
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    // ── Painel: progresso, submissão e atividades registradas ───────────────

    @GetMapping
    public String listar(@AuthenticationPrincipal DiscenteDetails details, Model model) {
        UUID discenteId = details.getDiscente().getId();

        model.addAttribute("discente", details.getDiscente());
        model.addAttribute("registros", registroService.listarDoDiscente(discenteId));

        try {
            model.addAttribute("progresso", registroService.obterProgresso(discenteId));
            model.addAttribute("submissao",
                    registroService.submissaoEmAberto(discenteId).orElse(null));
        } catch (NegocioException ex) {
            // Discente sem barema: a tela mostra o aviso em vez dos painéis
            model.addAttribute("avisoBarema", ex.getMessage());
        }
        model.addAttribute("ultimaSubmissao",
        registroService.historicoSubmissoes(discenteId)
        .stream().findFirst().orElse(null));
        return "discente/atividades/lista";
    }

    // ── Tela de registro: tipos disponíveis no barema ───────────────────────

    @GetMapping("/nova")
    public String exibirTipos(@AuthenticationPrincipal DiscenteDetails details,
                              Model model,
                              RedirectAttributes ra) {
        UUID discenteId = details.getDiscente().getId();
        try {
            var tipos = registroService.listarTiposDisponiveis(discenteId);
            model.addAttribute("tipos", tipos);
            model.addAttribute("tiposJson", toJson(tipos));
            model.addAttribute("progresso", registroService.obterProgresso(discenteId));
            model.addAttribute("submissao",
                    registroService.submissaoEmAberto(discenteId).orElse(null));
            model.addAttribute("form", new RegistroAtividadeRequest());
            model.addAttribute("dataMatricula",
                    details.getDiscente().getDataMatricula());
            return "discente/atividades/nova";
        } catch (NegocioException ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/discente/atividades";
        }
    }

    @PostMapping
    public String registrar(@AuthenticationPrincipal DiscenteDetails details,
                            @Valid @ModelAttribute("form") RegistroAtividadeRequest form,
                            BindingResult result,
                            @RequestParam(value = "comprovantes", required = false)
                            List<MultipartFile> comprovantes,
                            RedirectAttributes ra) {
        UUID discenteId = details.getDiscente().getId();

        if (result.hasErrors()) {
            ra.addFlashAttribute("erro", primeiraMensagem(result));
            return "redirect:/discente/atividades/nova";
        }
        try {
            registroService.registrar(discenteId, form, comprovantes);
            ra.addFlashAttribute("sucesso",
                    "Atividade registrada! Ela ficará pendente até a análise da coordenação.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        // Permanece na tela de tipos para permitir vários registros seguidos
        return "redirect:/discente/atividades/nova";
    }

    // ── Edição ──────────────────────────────────────────────────────────────

    @GetMapping("/{id}/editar")
    public String exibirFormularioEditar(@AuthenticationPrincipal DiscenteDetails details,
                                         @PathVariable UUID id,
                                         Model model,
                                         RedirectAttributes ra) {
        UUID discenteId = details.getDiscente().getId();
        try {
            var registro = registroService.buscar(id, discenteId);
            if (!registro.editavel()) {
                ra.addFlashAttribute("erro",
                        "Este registro já foi analisado e não pode mais ser alterado.");
                return "redirect:/discente/atividades";
            }

            RegistroAtividadeRequest form = new RegistroAtividadeRequest();
            form.setTipoAtividadeId(registro.tipoAtividadeId());
            form.setDescricao(registro.descricao());
            form.setDataInicio(registro.dataInicio());
            form.setDataFim(registro.dataFim());
            form.setQuantidadeUtilizacoes(registro.quantidadeUtilizacoes());

            model.addAttribute("form", form);
            model.addAttribute("registro", registro);
            return "discente/atividades/formulario";
        } catch (NegocioException ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/discente/atividades";
        }
    }

    @PostMapping("/{id}")
    public String atualizar(@AuthenticationPrincipal DiscenteDetails details,
                            @PathVariable UUID id,
                            @Valid @ModelAttribute("form") RegistroAtividadeRequest form,
                            BindingResult result,
                            @RequestParam(value = "comprovantes", required = false)
                            List<MultipartFile> comprovantes,
                            Model model,
                            RedirectAttributes ra) {
        UUID discenteId = details.getDiscente().getId();

        if (result.hasErrors()) {
            model.addAttribute("registro", registroService.buscar(id, discenteId));
            return "discente/atividades/formulario";
        }
        try {
            registroService.atualizar(id, discenteId, form, comprovantes);
            ra.addFlashAttribute("sucesso", "Registro atualizado com sucesso.");
            return "redirect:/discente/atividades";
        } catch (Exception ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("registro", registroService.buscar(id, discenteId));
            return "discente/atividades/formulario";
        }
    }

    // ── Exclusão ────────────────────────────────────────────────────────────

    @PostMapping("/{id}/excluir")
    public String excluir(@AuthenticationPrincipal DiscenteDetails details,
                          @PathVariable UUID id,
                          RedirectAttributes ra) {
        try {
            registroService.excluir(id, details.getDiscente().getId());
            ra.addFlashAttribute("sucesso", "Registro removido.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/discente/atividades";
    }

    @PostMapping("/comprovantes/{comprovanteId}/excluir")
    public String excluirComprovante(@AuthenticationPrincipal DiscenteDetails details,
                                     @PathVariable UUID comprovanteId,
                                     @RequestParam("registroId") UUID registroId,
                                     RedirectAttributes ra) {
        try {
            registroService.excluirComprovante(comprovanteId, details.getDiscente().getId());
            ra.addFlashAttribute("sucesso", "Comprovante removido.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/discente/atividades/" + registroId + "/editar";
    }

    // ── Submissão ───────────────────────────────────────────────────────────

    @PostMapping("/submeter")
    public String enviarSubmissao(@AuthenticationPrincipal DiscenteDetails details,
                                  RedirectAttributes ra) {
        try {
            registroService.enviarSubmissao(details.getDiscente().getId());
            ra.addFlashAttribute("sucesso",
                    "Submissão enviada! A coordenação foi notificada e fará a análise.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/discente/atividades";
    }

    // ── Download do comprovante ─────────────────────────────────────────────

    /**
     * A consulta já filtra pelo discente logado, então não há como baixar o
     * comprovante de outro aluno trocando o id na URL.
     */
    @GetMapping("/comprovantes/{comprovanteId}")
    public ResponseEntity<Resource> baixarComprovante(
            @AuthenticationPrincipal DiscenteDetails details,
            @PathVariable UUID comprovanteId) {

        Comprovante comprovante = comprovanteRepository
                .buscarDoDiscentePorId(comprovanteId, details.getDiscente().getId())
                .orElse(null);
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

     @GetMapping("/parecer")
    public String parecer(@AuthenticationPrincipal DiscenteDetails details,
                          Model model, RedirectAttributes ra) {
        UUID discenteId = details.getDiscente().getId();
        var ultima = registroService.historicoSubmissoes(discenteId)
                .stream().findFirst().orElse(null);

        if (ultima == null || !ultima.isTemParecer()) {
            ra.addFlashAttribute("erro", "Você ainda não possui parecer emitido.");
            return "redirect:/discente/atividades";
        }
        model.addAttribute("parecer", avaliacaoService.gerarParecer(ultima.id()));
        return "usuario/submissoes/parecer";
    }


    // ────────────────────────────────────────────────────────────────────────

    private String primeiraMensagem(BindingResult result) {
        return result.getFieldErrors().stream()
                .findFirst()
                .map(e -> e.getDefaultMessage())
                .orElse("Verifique os dados informados.");
    }

    /** Serializa para JSON usando o Jackson do projeto. */
    private String toJson(Object valor) {
        try {
            return JSON_MAPPER.writeValueAsString(valor);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Falha ao serializar os tipos de atividade: " + ex.getMessage(), ex);
        }
    }
}
