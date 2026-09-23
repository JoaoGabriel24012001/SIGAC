package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDateTime;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.StatusComprovante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Arquivo que comprova a realização de uma atividade.
 *
 * O conteúdo fica fora do banco; aqui ficam apenas os metadados e a
 * situação na triagem (ADR-06).
 */
@Entity
@Table(name = "comprovante")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comprovante extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_atividade_id", nullable = false)
    private RegistroAtividade registroAtividade;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    /** Nome gerado pela aplicação; não tem relação com o nome enviado. */
    @Column(name = "nome_armazenado", nullable = false, unique = true, length = 255)
    private String nomeArmazenado;

    @Column(name = "tipo_conteudo", nullable = false, length = 100)
    private String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    private Long tamanhoBytes;

    // ── Triagem ─────────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StatusComprovante status = StatusComprovante.PENDENTE;

    /** Motivo do encaminhamento à conferência ou da rejeição. */
    @Column(length = 500)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliado_por_id")
    private Usuario avaliadoPor;

    @Column(name = "avaliado_em")
    private LocalDateTime avaliadoEm;

    /** Registra a decisão tomada sobre este comprovante. */
    public void registrarDecisao(StatusComprovante novoStatus, String motivo, Usuario autor) {
        this.status = novoStatus;
        this.observacao = (motivo == null || motivo.isBlank()) ? null : motivo.trim();
        this.avaliadoPor = autor;
        this.avaliadoEm = LocalDateTime.now();
    }

    /**
     * Devolve o comprovante ao início da triagem. Usado quando o discente
     * reenvia a submissão: tudo é conferido de novo.
     */
    public void reiniciarTriagem() {
        this.status = StatusComprovante.PENDENTE;
        this.observacao = null;
        this.avaliadoPor = null;
        this.avaliadoEm = null;
    }

    public boolean isRejeitado() {
        return status == StatusComprovante.REJEITADO;
    }
}
