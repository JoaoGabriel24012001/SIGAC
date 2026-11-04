package br.edu.ifba.atividades_complementares.controller.usuario;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.relatorio.FiltroRelatorio;
import br.edu.ifba.atividades_complementares.dto.relatorio.Pagina;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.RelatorioService;
import br.edu.ifba.atividades_complementares.service.impl.ExportadorPlanilha;
import lombok.RequiredArgsConstructor;

/**
 * Relatórios (RF17), para o coordenador e a comissão de avaliação.
 *
 * Cada relatório tem a tela, com filtros na URL — dá para guardar ou
 * compartilhar o endereço de um recorte —, a impressão (que também serve
 * para salvar em PDF) e a exportação em planilha com os mesmos filtros.
 */
@Controller
@RequestMapping("/usuario/relatorios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COORDENADOR', 'AVALIADOR')")
public class RelatorioController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final RelatorioService relatorioService;
    private final ExportadorPlanilha exportador;

    // ── Visão geral ─────────────────────────────────────────────────────

    @GetMapping
    public String painel(Model model) {
        model.addAttribute("painel", relatorioService.painel());
        model.addAttribute("geradoEm", LocalDateTime.now());
        return "usuario/relatorios/painel";
    }

    // ── Discentes ───────────────────────────────────────────────────────

    @GetMapping("/discentes")
    public String discentes(@ModelAttribute("filtro") FiltroRelatorio filtro, Model model) {
        var relatorio = relatorioService.discentes(filtro);
        model.addAttribute("relatorio", relatorio);
        model.addAttribute("pagina", paginar(relatorio.linhas(), filtro));
        prepararFiltros(filtro, model);
        return "usuario/relatorios/discentes";
    }

    @GetMapping("/discentes/exportar")
    public ResponseEntity<byte[]> exportarDiscentes(@ModelAttribute FiltroRelatorio filtro,
                                                    @AuthenticationPrincipal UsuarioDetails details) {
        return planilha("discentes", exportador.discentes(
                relatorioService.discentes(filtro), descricao(filtro), autor(details)));
    }

    /** Detalhamento individual de um discente. */
    @GetMapping("/discentes/{id}")
    public String discente(@PathVariable String id, Model model, RedirectAttributes ra) {
        try {
            model.addAttribute("detalhe", relatorioService.discente(UUID.fromString(id)));
            model.addAttribute("geradoEm", LocalDateTime.now());
            return "usuario/relatorios/discente";
        } catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("erro", "Discente não encontrado.");
            return "redirect:/usuario/relatorios/discentes";
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/usuario/relatorios/discentes";
        }
    }

    // ── Submissões ──────────────────────────────────────────────────────

    @GetMapping("/submissoes")
    public String submissoes(@ModelAttribute("filtro") FiltroRelatorio filtro, Model model) {
        var relatorio = relatorioService.submissoes(filtro);
        model.addAttribute("relatorio", relatorio);
        model.addAttribute("pagina", paginar(relatorio.linhas(), filtro));
        model.addAttribute("diasParada", RelatorioService.DIAS_SEM_MOVIMENTACAO);
        prepararFiltros(filtro, model);
        return "usuario/relatorios/submissoes";
    }

    @GetMapping("/submissoes/exportar")
    public ResponseEntity<byte[]> exportarSubmissoes(@ModelAttribute FiltroRelatorio filtro,
                                                     @AuthenticationPrincipal UsuarioDetails details) {
        return planilha("submissoes", exportador.submissoes(
                relatorioService.submissoes(filtro), descricao(filtro), autor(details)));
    }

    // ── Categorias ──────────────────────────────────────────────────────

    @GetMapping("/categorias")
    public String categorias(@ModelAttribute("filtro") FiltroRelatorio filtro, Model model) {
        var relatorio = relatorioService.categorias(filtro);
        model.addAttribute("relatorio", relatorio);
        model.addAttribute("pagina", paginar(relatorio.tipos().linhas(), filtro));
        prepararFiltros(filtro, model);
        return "usuario/relatorios/categorias";
    }

    @GetMapping("/categorias/exportar")
    public ResponseEntity<byte[]> exportarCategorias(@ModelAttribute FiltroRelatorio filtro,
                                                     @AuthenticationPrincipal UsuarioDetails details) {
        return planilha("categorias", exportador.categorias(
                relatorioService.categorias(filtro), descricao(filtro), autor(details)));
    }

    // ── Turmas ──────────────────────────────────────────────────────────

    @GetMapping("/turmas")
    public String turmas(@ModelAttribute("filtro") FiltroRelatorio filtro, Model model) {
        model.addAttribute("relatorio", relatorioService.turmas(filtro));
        prepararFiltros(filtro, model);
        return "usuario/relatorios/turmas";
    }

    @GetMapping("/turmas/exportar")
    public ResponseEntity<byte[]> exportarTurmas(@ModelAttribute FiltroRelatorio filtro,
                                                 @AuthenticationPrincipal UsuarioDetails details) {
        return planilha("turmas", exportador.turmas(
                relatorioService.turmas(filtro), descricao(filtro), autor(details)));
    }

    // ── Equipe ──────────────────────────────────────────────────────────

    @GetMapping("/equipe")
    public String equipe(@ModelAttribute("filtro") FiltroRelatorio filtro, Model model) {
        model.addAttribute("relatorio", relatorioService.equipe(filtro));
        prepararFiltros(filtro, model);
        return "usuario/relatorios/equipe";
    }

    @GetMapping("/equipe/exportar")
    public ResponseEntity<byte[]> exportarEquipe(@ModelAttribute FiltroRelatorio filtro,
                                                 @AuthenticationPrincipal UsuarioDetails details) {
        return planilha("equipe", exportador.equipe(
                relatorioService.equipe(filtro), descricao(filtro), autor(details)));
    }

    // ────────────────────────────────────────────────────────────────────

    /** O que toda tela com filtros usa: listas de seleção e o resumo do recorte. */
    private void prepararFiltros(FiltroRelatorio filtro, Model model) {
        model.addAttribute("opcoes", relatorioService.opcoes());
        model.addAttribute("descricaoFiltros", descricao(filtro));
        model.addAttribute("geradoEm", LocalDateTime.now());
    }

    /**
     * Só a página pedida vai para a tela; os totais do topo já foram
     * calculados sobre o recorte inteiro, e a exportação leva tudo.
     */
    private static <T> Pagina<T> paginar(List<T> linhas, FiltroRelatorio filtro) {
        return Pagina.de(linhas, filtro.paginaEscolhida(), filtro.tamanhoEscolhido());
    }

    private List<String> descricao(FiltroRelatorio filtro) {
        return relatorioService.descreverFiltros(filtro);
    }

    private static String autor(UsuarioDetails details) {
        return details == null ? null : details.getUsuario().getNome();
    }

    private static ResponseEntity<byte[]> planilha(String nome, byte[] conteudo) {
        String arquivo = "relatorio-" + nome + "-" + LocalDateTime.now().format(CARIMBO) + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo).build().toString())
                .body(conteudo);
    }
}
