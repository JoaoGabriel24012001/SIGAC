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
 * Token de redefinição de senha, válido uma única vez e por tempo limitado.
 *
 * Guarda-se apenas o resumo criptográfico: o valor original existe somente
 * no link enviado por e-mail. Quem tiver acesso ao banco não consegue
 * reconstruí-lo.
 */
@Entity
@Table(name = "token_recuperacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenRecuperacao extends BaseEntity {

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discente_id")
    private Discente discente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(name = "usado_em")
    private LocalDateTime usadoEm;

    public boolean isExpirado() {
        return LocalDateTime.now().isAfter(expiraEm);
    }

    public boolean isUsado() {
        return usadoEm != null;
    }

    public boolean isValido() {
        return !isExpirado() && !isUsado();
    }

    public void marcarUsado() {
        this.usadoEm = LocalDateTime.now();
    }
}
