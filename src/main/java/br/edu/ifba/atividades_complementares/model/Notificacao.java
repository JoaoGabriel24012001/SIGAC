package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDateTime;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.StatusNotificacao;
import br.edu.ifba.atividades_complementares.model.enums.TipoNotificacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Uma mensagem na fila de envio.
 *
 * O corpo é gravado já renderizado, de modo que o envio não depende de
 * reconstruir o conteúdo — e o histórico registra exatamente o que saiu.
 */
@Entity
@Table(name = "notificacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notificacao extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoNotificacao tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusNotificacao status;

    @Column(nullable = false, length = 150)
    private String destinatario;

    @Column(nullable = false, length = 200)
    private String assunto;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String corpo;

    @Column(nullable = false)
    @Builder.Default
    private Integer tentativas = 0;

    @Column(name = "ultimo_erro", length = 500)
    private String ultimoErro;

    @Column(name = "enviada_em")
    private LocalDateTime enviadaEm;

    public void registrarSucesso() {
        this.status = StatusNotificacao.ENVIADA;
        this.enviadaEm = LocalDateTime.now();
        this.ultimoErro = null;
    }

    /**
     * Contabiliza a tentativa e guarda o motivo. Ao esgotar o número de
     * tentativas, a mensagem é marcada como falha definitiva.
     */
    public void registrarFalha(String motivo, int maxTentativas) {
        this.tentativas = (this.tentativas == null ? 0 : this.tentativas) + 1;
        this.ultimoErro = (motivo == null) ? "Erro desconhecido"
                : motivo.substring(0, Math.min(motivo.length(), 500));
        if (this.tentativas >= maxTentativas) {
            this.status = StatusNotificacao.FALHOU;
        }
    }
}
