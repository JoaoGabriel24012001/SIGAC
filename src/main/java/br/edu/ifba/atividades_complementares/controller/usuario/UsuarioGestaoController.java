package br.edu.ifba.atividades_complementares.controller.usuario;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifba.atividades_complementares.dto.request.UsuarioEdicaoRequest;
import br.edu.ifba.atividades_complementares.dto.response.UsuarioResponse;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.security.UsuarioDetails;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import br.edu.ifba.atividades_complementares.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Relação e edição dos usuários institucionais.
 *
 * Consultar é permitido aos perfis administrativos; alterar cabe ao
 * Coordenador e ao Super Administrador.
 */
@Controller
@RequestMapping("/usuario/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COORDENADOR')")
public class UsuarioGestaoController {

    private final UsuarioService usuarioService;
    private final BloqueioLoginService bloqueioLoginService;

    @GetMapping
    public String listar(@AuthenticationPrincipal UsuarioDetails details,
                         @RequestParam(value = "q", required = false) String q,
                         @RequestParam(value = "perfil", required = false) String perfil,
                         Model model) {

        PerfilUsuario filtro = null;
        if (perfil != null && !perfil.isBlank()) {
            try {
                filtro = PerfilUsuario.valueOf(perfil);
            } catch (IllegalArgumentException ignorado) {
                // filtro inválido na URL: trata como "todos"
            }
        }

        model.addAttribute("usuarios", usuarioService.listar(q, filtro));
        model.addAttribute("termo", q);
        model.addAttribute("perfilSelecionado", filtro != null ? filtro.name() : "");
        model.addAttribute("perfis", PerfilUsuario.values());
        model.addAttribute("usuarioAtualId", details.getUsuario().getId());
        model.addAttribute("bloqueados", bloqueioLoginService.identificadoresBloqueados(TipoConta.USUARIO));
        return "usuario/usuarios/lista";
    }

    @PostMapping("/{id}")
    public String atualizar(@AuthenticationPrincipal UsuarioDetails details,
                            @PathVariable UUID id,
                            @Valid @ModelAttribute UsuarioEdicaoRequest request,
                            BindingResult result,
                            @RequestParam(value = "q", required = false) String q,
                            RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("erro", result.getFieldErrors().stream()
                    .findFirst().map(e -> e.getDefaultMessage())
                    .orElse("Verifique os dados informados."));
            return redirecionar(q);
        }

        try {
            usuarioService.atualizar(id, request, details.getUsuario());
            ra.addFlashAttribute("sucesso", "Cadastro atualizado.");
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return redirecionar(q);
    }

    /**
     * Libera o acesso de um usuário bloqueado por tentativas de login sem
     * sucesso (RF03), antes de o bloqueio vencer sozinho.
     */
    @PostMapping("/{id}/liberar-acesso")
    public String liberarAcesso(@PathVariable UUID id,
                                @RequestParam(value = "q", required = false) String q,
                                RedirectAttributes ra) {
        try {
            UsuarioResponse usuario = usuarioService.buscarPorId(id);
            if (bloqueioLoginService.liberar(TipoConta.USUARIO, usuario.email())) {
                ra.addFlashAttribute("sucesso", "Acesso de " + usuario.nome() + " liberado.");
            } else {
                ra.addFlashAttribute("sucesso", "O acesso de " + usuario.nome() + " não estava bloqueado.");
            }
        } catch (Exception ex) {
            ra.addFlashAttribute("erro", ex.getMessage());
        }
        return redirecionar(q);
    }

    private String redirecionar(String q) {
        return (q == null || q.isBlank())
                ? "redirect:/usuario/usuarios"
                : "redirect:/usuario/usuarios?q=" + q;
    }
}
