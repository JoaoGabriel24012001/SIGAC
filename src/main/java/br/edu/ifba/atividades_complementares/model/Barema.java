package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDateTime;

import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "barema")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Barema extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(name = "ano_ppc", nullable = false)
    private Short anoPpc;

    @Column(name = "horas_totais_exigidas", nullable = false)
    private Integer horasTotaisExigidas;

    @Column(name = "minimo_categorias", nullable = false)
    private Integer minimoCategorias;

    @Column(name = "cod_importacao", unique = true, length = 255)
    private String codImportacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    /**
     * Barema inativo deixa de ser oferecido para novos vínculos (cadastro
     * manual e importação), mas continua valendo para os discentes que já o
     * utilizam (RF13).
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean ativo = true;

    @Column(name = "inativado_em")
    private LocalDateTime inativadoEm;

    public void inativar(LocalDateTime quando) {
        this.ativo = false;
        this.inativadoEm = quando;
    }

    public void reativar() {
        this.ativo = true;
        this.inativadoEm = null;
    }
}
