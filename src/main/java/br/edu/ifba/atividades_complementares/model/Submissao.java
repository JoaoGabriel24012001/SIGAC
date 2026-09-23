package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDateTime;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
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
 * Envio do conjunto de atividades do discente.
 *
 * Percorre pré-análise, conferência (quando necessária) e análise. Os totais
 * são gravados no envio, preservando o que foi efetivamente submetido.
 */
@Entity
@Table(name = "submissao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Submissao extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discente_id", nullable = false)
    private Discente discente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSubmissao status;

    @Column(name = "horas_no_envio", nullable = false)
    private Integer horasNoEnvio;

    @Column(name = "categorias_no_envio", nullable = false)
    private Integer categoriasNoEnvio;

    @Column(name = "total_atividades", nullable = false)
    private Integer totalAtividades;

    @Column(length = 500)
    private String observacao;

    // ── Pré-análise ─────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pre_analise_por_id")
    private Usuario preAnalisePor;

    @Column(name = "pre_analise_em")
    private LocalDateTime preAnaliseEm;

    // ── Conferência ─────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conferencia_por_id")
    private Usuario conferenciaPor;

    @Column(name = "conferencia_em")
    private LocalDateTime conferenciaEm;

    // ── Análise ─────────────────────────────────────────────────────────

    /** Quem encerrou a análise; a decisão é do colegiado. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analisado_por_id")
    private Usuario analisadoPor;

    @Column(name = "analisado_em")
    private LocalDateTime analisadoEm;

    @Column(name = "parecer_emitido_em")
    private LocalDateTime parecerEmitidoEm;

        /**
     * Código impresso no rodapé do parecer. Só existe depois que a avaliação
     * é encerrada: parecer parcial não recebe código.
     */
    @Column(name = "codigo_verificacao", unique = true, length = 20)
    private String codigoVerificacao;

    /**
     * Cópia do parecer em JSON, gravada no instante da emissão.
     * A reimpressão serve esta cópia, e não um novo cálculo.
     */
    @Column(name = "parecer_snapshot", columnDefinition = "TEXT")
    private String parecerSnapshot;

    public void registrarPreAnalise(Usuario avaliador) {
        this.preAnalisePor = avaliador;
        this.preAnaliseEm = LocalDateTime.now();
    }

    public void registrarConferencia(Usuario conferente) {
        this.conferenciaPor = conferente;
        this.conferenciaEm = LocalDateTime.now();
    }

    public void registrarAnalise(Usuario ultimoAvaliador) {
        if (ultimoAvaliador != null) {
            this.analisadoPor = ultimoAvaliador;
        }
        this.analisadoEm = LocalDateTime.now();
    }

    /** Verdadeiro quando o parecer já foi emitido e pode ser consultado. */
    public boolean isTemParecer() {
        return parecerEmitidoEm != null;
    }

    /** Limpa os carimbos das etapas, para um novo ciclo após devolução. */
    public void reiniciarCiclo() {
        this.preAnalisePor = null;
        this.preAnaliseEm = null;
        this.conferenciaPor = null;
        this.conferenciaEm = null;
        this.analisadoEm = null;
    }
    /** Verdadeiro quando o parecer definitivo já foi emitido e gravado. */
    public boolean isParecerGravado() {
        return codigoVerificacao != null && parecerSnapshot != null;
    }
}
