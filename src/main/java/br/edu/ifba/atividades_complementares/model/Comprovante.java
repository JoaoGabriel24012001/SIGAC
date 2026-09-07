package br.edu.ifba.atividades_complementares.model;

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

    /** Nome que o arquivo tinha na máquina do discente (apenas exibição). */
    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    /** Nome gerado pelo sistema para gravar em disco. Nunca vem do usuário. */
    @Column(name = "nome_armazenado", nullable = false, unique = true, length = 255)
    private String nomeArmazenado;

    @Column(name = "tipo_conteudo", nullable = false, length = 100)
    private String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    private Long tamanhoBytes;
}
