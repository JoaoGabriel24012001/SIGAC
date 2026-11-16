package br.edu.ifba.atividades_complementares.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.TokenRecuperacao;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.repository.TokenRecuperacaoRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import br.edu.ifba.atividades_complementares.service.EnviadorEmail;
import br.edu.ifba.atividades_complementares.service.RecuperacaoSenhaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Recuperação de senha para discentes e usuários institucionais.
 *
 * O e-mail é enviado de forma SÍNCRONA, e não pela fila: aqui a pessoa está
 * esperando a mensagem chegar. Uma demora de meio minuto a levaria a pedir
 * outro link, gerando tokens desnecessários.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecuperacaoSenhaServiceImpl implements RecuperacaoSenhaService {

    private final TokenRecuperacaoRepository tokenRepository;
    private final DiscenteRepository discenteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EnviadorEmail enviadorEmail;
    private final MontadorEmail montadorEmail;
    private final BloqueioLoginService bloqueioLoginService;

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int TAMANHO_TOKEN_BYTES = 32;
    private static final int SENHA_TAMANHO_MINIMO = 8;

    @Value("${app.url-base:http://localhost:8080}")
    private String urlBase;

    @Value("${app.recuperacao-senha.validade-minutos:30}")
    private int validadeMinutos;

    @Value("${app.recuperacao-senha.max-pedidos-por-hora:3}")
    private int maxPedidosPorHora;

    // ────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void solicitar(String email) {
        if (email == null || email.isBlank()) return;
        String alvo = email.trim().toLowerCase();

        Optional<Discente> discente = discenteRepository.findByEmail(alvo);
        if (discente.isPresent()) {
            // Discente ainda sem cadastro concluído não tem senha a redefinir
            if (discente.get().getSenhaHash() == null) return;
            gerarEEnviar(discente.get(), null, discente.get().getNome(), alvo);
            return;
        }

        usuarioRepository.findByEmail(alvo)
                .ifPresent(u -> gerarEEnviar(null, u, u.getNome(), alvo));

        // Ausente dos dois cadastros: encerra em silêncio, sem revelar nada
    }

    @Override
    @Transactional(readOnly = true)
    public boolean tokenValido(String token) {
        return buscarToken(token).map(TokenRecuperacao::isValido).orElse(false);
    }

    @Override
    @Transactional
    public void redefinir(String token, String novaSenha, String confirmacao) {
        if (novaSenha == null || novaSenha.length() < SENHA_TAMANHO_MINIMO) {
            throw new NegocioException(
                    "A senha deve ter no mínimo " + SENHA_TAMANHO_MINIMO + " caracteres.");
        }
        if (!novaSenha.equals(confirmacao)) {
            throw new NegocioException("As senhas não conferem.");
        }

        TokenRecuperacao registro = buscarToken(token)
                .orElseThrow(() -> new NegocioException(
                        "Link inválido. Solicite uma nova redefinição de senha."));

        if (registro.isUsado()) {
            throw new NegocioException(
                    "Este link já foi utilizado. Solicite uma nova redefinição de senha.");
        }
        if (registro.isExpirado()) {
            throw new NegocioException(
                    "Este link expirou. Solicite uma nova redefinição de senha.");
        }

        String cifrada = passwordEncoder.encode(novaSenha);

        // Quem redefine a senha provou ter acesso ao e-mail da conta: um
        // bloqueio por tentativas malsucedidas deixa de fazer sentido (RF03).
        if (registro.getDiscente() != null) {
            Discente d = registro.getDiscente();
            d.setSenhaHash(cifrada);
            discenteRepository.save(d);
            bloqueioLoginService.liberar(TipoConta.DISCENTE, d.getEmail());
        } else if (registro.getUsuario() != null) {
            Usuario u = registro.getUsuario();
            u.setSenhaHash(cifrada);
            usuarioRepository.save(u);
            bloqueioLoginService.liberar(TipoConta.USUARIO, u.getEmail());
        } else {
            throw new NegocioException("Link inválido. Solicite uma nova redefinição de senha.");
        }

        registro.marcarUsado();
        tokenRepository.save(registro);
    }

    // ────────────────────────────────────────────────────────────────────

    private void gerarEEnviar(Discente discente, Usuario usuario, String nome, String email) {
        LocalDateTime umaHoraAtras = LocalDateTime.now().minusHours(1);

        // Limita os pedidos para que a tela não vire ferramenta de importunação
        long recentes = (discente != null)
                ? tokenRepository.countByDiscenteIdAndCriadoEmAfter(discente.getId(), umaHoraAtras)
                : tokenRepository.countByUsuarioIdAndCriadoEmAfter(usuario.getId(), umaHoraAtras);

        if (recentes >= maxPedidosPorHora) {
            log.info("Pedido de recuperação ignorado por limite horário: {}", email);
            return;
        }

        // Um novo link invalida os anteriores
        if (discente != null) {
            tokenRepository.invalidarDoDiscente(discente.getId());
        } else {
            tokenRepository.invalidarDoUsuario(usuario.getId());
        }

        String token = gerarToken();

        tokenRepository.save(TokenRecuperacao.builder()
                .tokenHash(resumo(token))
                .discente(discente)
                .usuario(usuario)
                .expiraEm(LocalDateTime.now().plusMinutes(validadeMinutos))
                .build());

        String link = urlBase + "/redefinir-senha?token=" + token;

        String corpo = montadorEmail.montar(
                "Redefinição de senha",
                "Olá, " + escapar(primeiroNome(nome)) + ",",
                List.of(
                        "Recebemos um pedido para redefinir a senha da sua conta no SIGAC, "
                                + "o sistema de atividades complementares do IFBA.",
                        "O link abaixo vale por " + validadeMinutos
                                + " minutos e pode ser usado uma única vez."
                ),
                "Redefinir minha senha", link,
                "Se não foi você quem solicitou, ignore esta mensagem: "
                        + "sua senha atual continua válida.");

        // Envio direto: quem pediu está aguardando o e-mail chegar
        try {
            enviadorEmail.enviar(email, "Redefinição de senha", corpo);
        } catch (Exception ex) {
            log.error("Falha ao enviar o link de recuperação para {}: {}", email, ex.getMessage());
            throw new NegocioException(
                    "Não foi possível enviar o e-mail no momento. Tente novamente em alguns minutos.");
        }
    }

    private Optional<TokenRecuperacao> buscarToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return tokenRepository.buscarPorHash(resumo(token));
    }

    /** Token aleatório criptograficamente seguro, seguro para uso em URL. */
    private String gerarToken() {
        byte[] bytes = new byte[TAMANHO_TOKEN_BYTES];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Resumo SHA-256 em hexadecimal: é o que vai para o banco. */
    private String resumo(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(valor.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Algoritmo de resumo indisponível", ex);
        }
    }

    private String escapar(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;")
                    .replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String primeiroNome(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) return "";
        return nomeCompleto.trim().split("\\s+")[0];
    }
}
