package br.edu.ifba.atividades_complementares.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.model.TentativaLogin;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.repository.TentativaLoginRepository;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import lombok.extern.slf4j.Slf4j;

/**
 * Conta as tentativas malsucedidas por identificador e aplica o bloqueio
 * temporário.
 *
 * Os três parâmetros vêm da configuração: quantas falhas são toleradas, em
 * que janela de tempo elas se acumulam e por quanto tempo o acesso fica
 * bloqueado. Um máximo igual a zero desliga o bloqueio.
 */
@Service
@Slf4j
public class BloqueioLoginServiceImpl implements BloqueioLoginService {

    /** Tamanho da coluna do identificador; o que passar disso é cortado. */
    private static final int TAMANHO_MAXIMO_IDENTIFICADOR = 150;

    private final TentativaLoginRepository repository;
    private final Clock relogio;
    private final int maximoTentativas;
    private final Duration janela;
    private final Duration duracaoBloqueio;

    public BloqueioLoginServiceImpl(
            TentativaLoginRepository repository,
            Clock relogio,
            @Value("${app.seguranca.login.max-tentativas:5}") int maximoTentativas,
            @Value("${app.seguranca.login.janela-minutos:15}") int janelaMinutos,
            @Value("${app.seguranca.login.bloqueio-minutos:15}") int bloqueioMinutos) {
        this.repository = repository;
        this.relogio = relogio;
        this.maximoTentativas = maximoTentativas;
        this.janela = Duration.ofMinutes(Math.max(1, janelaMinutos));
        this.duracaoBloqueio = Duration.ofMinutes(Math.max(1, bloqueioMinutos));
    }

    @Override
    @Transactional(readOnly = true)
    public long minutosRestantes(TipoConta tipo, String identificador) {
        String chave = normalizar(identificador);
        if (chave == null || !ativo()) {
            return 0;
        }
        LocalDateTime agora = agora();
        return repository.findByTipoContaAndIdentificador(tipo, chave)
                .map(t -> t.minutosRestantes(agora))
                .orElse(0L);
    }

    @Override
    @Transactional
    public boolean registrarFalha(TipoConta tipo, String identificador) {
        String chave = normalizar(identificador);
        if (chave == null || !ativo()) {
            return false;
        }
        LocalDateTime agora = agora();

        repository.garantirRegistro(UUID.randomUUID(), tipo.name(), chave, agora);
        TentativaLogin tentativa = repository.buscarParaAtualizar(tipo, chave)
                .orElseThrow(() -> new IllegalStateException(
                        "Registro de tentativas não encontrado após a criação."));

        boolean bloqueou = tentativa.registrarFalha(agora, maximoTentativas, janela, duracaoBloqueio);
        repository.save(tentativa);

        if (bloqueou) {
            log.warn("Acesso bloqueado por {} min após {} tentativas sem sucesso: {} ({})",
                    duracaoBloqueio.toMinutes(), maximoTentativas, chave, tipo);
        }
        return bloqueou;
    }

    @Override
    @Transactional
    public void registrarSucesso(TipoConta tipo, String identificador) {
        liberar(tipo, identificador);
    }

    @Override
    @Transactional
    public boolean liberar(TipoConta tipo, String identificador) {
        String chave = normalizar(identificador);
        if (chave == null) {
            return false;
        }
        return repository.remover(tipo, chave) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> identificadoresBloqueados(TipoConta tipo) {
        if (!ativo()) {
            return Set.of();
        }
        return repository.buscarBloqueadas(tipo, agora()).stream()
                .map(TentativaLogin::getIdentificador)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    @Transactional
    public int removerAntigos() {
        LocalDateTime agora = agora();
        // Um dia de folga além da janela: nada do que é apagado ainda conta.
        return repository.removerAntigos(agora, agora.minus(janela).minusDays(1));
    }

    @Override
    public int duracaoBloqueioMinutos() {
        return (int) duracaoBloqueio.toMinutes();
    }

    private boolean ativo() {
        return maximoTentativas > 0;
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }

    /**
     * Mesma grafia para o mesmo e-mail: sem espaços nas pontas e em
     * minúsculas. Devolve nulo quando não há o que contar.
     */
    static String normalizar(String identificador) {
        if (identificador == null) {
            return null;
        }
        String chave = identificador.trim().toLowerCase(Locale.ROOT);
        if (chave.isEmpty()) {
            return null;
        }
        return chave.length() > TAMANHO_MAXIMO_IDENTIFICADOR
                ? chave.substring(0, TAMANHO_MAXIMO_IDENTIFICADOR)
                : chave;
    }
}
