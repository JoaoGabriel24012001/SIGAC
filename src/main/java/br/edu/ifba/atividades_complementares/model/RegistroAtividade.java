package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDate;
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

    /** Só é editável pelo discente enquanto ninguém avaliou. */
    public boolean isEditavel() {
        return status == StatusRegistro.PENDENTE;
    }

    /** Valor de uma única utilização, conforme gravado no cadastro. */
    public int getValorUnitario() {
        int qtd = (quantidadeUtilizacoes == null || quantidadeUtilizacoes < 1)
                ? 1 : quantidadeUtilizacoes;
        return (valorComputado == null ? 0 : valorComputado) / qtd;
    }

    /** Verdadeiro quando a atividade se estendeu por um intervalo de dias. */
    public boolean isPeriodo() {
        return dataFim != null;
    }
}
