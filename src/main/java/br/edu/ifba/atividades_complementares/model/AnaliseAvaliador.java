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

/**
 * Participação de um avaliador na análise de uma submissão.
 *
 * A submissão só é encerrada quando todos os participantes tiverem concluído
 * sua análise — ou sido dispensados pelo coordenador, saída necessária quando
 * um avaliador se afasta e a submissão ficaria travada.
 */
@Entity
@Table(name = "analise_avaliador")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnaliseAvaliador extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submissao_id", nullable = false)
    private Submissao submissao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliador_id", nullable = false)
    private Usuario avaliador;

    @Column(name = "concluida_em")
    private LocalDateTime concluidaEm;

    @Column(name = "dispensado_em")
    private LocalDateTime dispensadoEm;

    @Column(name = "motivo_dispensa", length = 300)
    private String motivoDispensa;

    public boolean isConcluida() {
        return concluidaEm != null;
    }

    public boolean isDispensado() {
        return dispensadoEm != null;
    }

    /** Já cumpriu seu papel: concluiu a análise ou foi dispensado dela. */
    public boolean isResolvida() {
        return isConcluida() || isDispensado();
    }

    public void concluir() {
        this.concluidaEm = LocalDateTime.now();
    }

    /** Desfaz a conclusão, para quando o colegiado reabre a discussão. */
    public void reabrir() {
        this.concluidaEm = null;
    }

    public void dispensar(String motivo) {
        this.dispensadoEm = LocalDateTime.now();
        this.motivoDispensa = motivo;
        this.concluidaEm = null;
    }
}
