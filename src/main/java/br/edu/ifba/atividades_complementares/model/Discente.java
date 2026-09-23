package br.edu.ifba.atividades_complementares.model;

import java.time.LocalDate;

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
@Table(name = "discente")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Discente extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /** Nulo enquanto o discente não concluir o próprio cadastro. */
    @Column(name = "senha_hash", nullable = true)
    private String senhaHash;

    @Column(nullable = false, unique = true, length = 30)
    private String matricula;

    @Column(length = 20)
    private String telefone;

    /**
     * Ingresso do discente no curso, conforme a planilha da coordenação.
     *
     * Atividades anteriores a esta data não podem ser registradas. É opcional
     * porque nem toda planilha traz a coluna, e discentes importados antes
     * desta funcionalidade não a possuem — nesses casos a regra não se aplica.
     */
    @Column(name = "data_matricula")
    private LocalDate dataMatricula;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barema_id")
    private Barema barema;

    /** Verdadeiro quando o discente já definiu sua senha. */
    public boolean isCadastroCompleto() {
        return senhaHash != null;
    }

    /**
     * Verdadeiro quando a data informada é anterior ao ingresso no curso.
     * Sem data de matrícula registrada, nada pode ser afirmado.
     */
    public boolean anteriorAMatricula(LocalDate data) {
        return dataMatricula != null && data != null && data.isBefore(dataMatricula);
    }
}
