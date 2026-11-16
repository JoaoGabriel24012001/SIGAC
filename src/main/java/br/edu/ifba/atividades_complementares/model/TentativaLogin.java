package br.edu.ifba.atividades_complementares.model;

import java.time.Duration;
import java.time.LocalDateTime;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tentativas malsucedidas de autenticação de um identificador (RF03).
 *
 * A contagem é feita pelo e-mail digitado, e não pela conta: assim o
 * bloqueio vale também para e-mails que não existem no cadastro, e a
 * mensagem de bloqueio não revela quais contas existem.
 */
@Entity
@Table(
    name = "tentativa_login",
    uniqueConstraints = @UniqueConstraint(
            name = "uq_tentativa_login", columnNames = {"tipo_conta", "identificador"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TentativaLogin extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_conta", nullable = false, length = 20)
    private TipoConta tipoConta;

    /** E-mail informado na tela de login, sem espaços e em minúsculas. */
    @Column(nullable = false, length = 150)
    private String identificador;

    /** Falhas acumuladas na janela de contagem em curso. */
    @Column(nullable = false)
    @Builder.Default
    private int falhas = 0;

    @Column(name = "primeira_falha_em")
    private LocalDateTime primeiraFalhaEm;

    @Column(name = "ultima_falha_em")
    private LocalDateTime ultimaFalhaEm;

    /** Preenchido quando o limite é atingido; nulo se nunca houve bloqueio. */
    @Column(name = "bloqueado_ate")
    private LocalDateTime bloqueadoAte;

    /** Verdadeiro enquanto o bloqueio estiver em vigor. */
    public boolean isBloqueada(LocalDateTime agora) {
        return bloqueadoAte != null && agora.isBefore(bloqueadoAte);
    }

    /**
     * Minutos que faltam para o bloqueio terminar, arredondados para cima.
     * Zero quando não há bloqueio em vigor.
     */
    public long minutosRestantes(LocalDateTime agora) {
        if (!isBloqueada(agora)) {
            return 0;
        }
        long segundos = Duration.between(agora, bloqueadoAte).getSeconds();
        return Math.max(1, (segundos + 59) / 60);
    }

    /**
     * Conta uma tentativa malsucedida.
     *
     * As falhas só se acumulam dentro da janela: passada a janela desde a
     * primeira falha, ou vencido um bloqueio anterior, a contagem recomeça.
     * Enquanto o bloqueio vigora nada é contado — as tentativas nem chegam
     * a ter a senha conferida.
     *
     * @return verdadeiro quando esta falha atingiu o limite e bloqueou o acesso
     */
    public boolean registrarFalha(LocalDateTime agora, int maximoTentativas,
                                  Duration janela, Duration duracaoBloqueio) {
        if (isBloqueada(agora)) {
            return false;
        }

        boolean bloqueioVencido = bloqueadoAte != null;
        boolean janelaVencida = primeiraFalhaEm == null
                || agora.isAfter(primeiraFalhaEm.plus(janela));
        if (bloqueioVencido || janelaVencida) {
            falhas = 0;
            primeiraFalhaEm = agora;
            bloqueadoAte = null;
        }

        falhas++;
        ultimaFalhaEm = agora;

        if (falhas >= maximoTentativas) {
            bloqueadoAte = agora.plus(duracaoBloqueio);
            return true;
        }
        return false;
    }
}
