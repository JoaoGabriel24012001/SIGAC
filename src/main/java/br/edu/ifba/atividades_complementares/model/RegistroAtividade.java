package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "registro_atividade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistroAtividade extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discente_id", nullable = false)
    private Discente discente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_atividade_id", nullable = false)
    private TipoAtividade tipoAtividade;

    /** Barema vigente quando o registro foi criado. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "barema_id", nullable = false)
    private Barema barema;

    @Column(nullable = false, length = 500)
    private String descricao;

    /** Data de realização; para atividades de um dia só, é a única informada. */
    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    /**
     * Término da atividade, quando ela se estende por um período.
     * Nulo significa que a atividade ocorreu em um único dia.
     */
    @Column(name = "data_fim")
    private LocalDate dataFim;

    /**
     * Quantas utilizações do tipo este registro consome. Um mesmo comprovante
     * pode corresponder a mais de uma — por exemplo, um histórico que atesta
     * duas disciplinas optativas.
     */
    @Column(name = "quantidade_utilizacoes", nullable = false)
    @Builder.Default
    private Integer quantidadeUtilizacoes = 1;

    /**
     * Valor total do registro conforme o barema no momento do cadastro,
     * já multiplicado pela quantidade de utilizações.
     */
    @Column(name = "valor_computado", nullable = false)
    private Integer valorComputado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusRegistro status;

    @Column(name = "observacao_avaliador", length = 500)
    private String observacaoAvaliador;

    // ── Autoria da última decisão ───────────────────────────────────────
    // Quem por último aprovou, rejeitou, devolveu ou corrigiu este registro.
    // Serve para o colegiado saber o que já foi decidido e por quem.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliado_por_id")
    private Usuario avaliadoPor;

    @Column(name = "avaliado_em")
    private LocalDateTime avaliadoEm;

    // ── Rastro da correção ──────────────────────────────────────────────
    // Preservam o que o discente cadastrou, para que a alteração fique
    // visível a ele. Só são preenchidos na primeira correção.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_atividade_original_id")
    private TipoAtividade tipoAtividadeOriginal;

    @Column(name = "quantidade_original")
    private Integer quantidadeOriginal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrigido_por_id")
    private Usuario corrigidoPor;

    @Column(name = "corrigido_em")
    private LocalDateTime corrigidoEm;

    @OneToMany(
            mappedBy = "registroAtividade",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Comprovante> comprovantes = new ArrayList<>();

    /** Vincula o comprovante nos dois sentidos (evita registro órfão). */
    public void adicionarComprovante(Comprovante comprovante) {
        comprovante.setRegistroAtividade(this);
        this.comprovantes.add(comprovante);
    }

    /** O discente pode alterar enquanto pendente ou devolvido para correção. */
    public boolean isEditavel() {
        return status != null && status.permiteEdicao();
    }

    /** Verdadeiro quando a atividade se estendeu por um intervalo de dias. */
    public boolean isPeriodo() {
        return dataFim != null;
    }

    /** Verdadeiro quando o avaliador alterou o tipo ou a quantidade. */
    public boolean isCorrigido() {
        return corrigidoEm != null;
    }

    /** Valor de uma única utilização, conforme gravado no cadastro. */
    public int getValorUnitario() {
        int qtd = (quantidadeUtilizacoes == null || quantidadeUtilizacoes < 1)
                ? 1 : quantidadeUtilizacoes;
        return (valorComputado == null ? 0 : valorComputado) / qtd;
    }

    /**
     * Guarda o estado original antes da primeira correção. Chamadas
     * seguintes não sobrescrevem: o que interessa é o que o discente
     * cadastrou, não o passo intermediário.
     */
    public void preservarOriginalSeNecessario() {
        if (corrigidoEm == null) {
            this.tipoAtividadeOriginal = this.tipoAtividade;
            this.quantidadeOriginal = this.quantidadeUtilizacoes;
        }
    }

    /** Registra quem acabou de agir sobre este registro. */
    public void registrarAvaliacao(Usuario avaliador) {
        this.avaliadoPor = avaliador;
        this.avaliadoEm = LocalDateTime.now();
    }

    /**
     * Devolve o registro ao estado pendente, limpando a decisão anterior.
     * Usado quando o discente altera uma atividade devolvida.
     */
    public void limparAvaliacao() {
        this.avaliadoPor = null;
        this.avaliadoEm = null;
        this.observacaoAvaliador = null;
    }
}
