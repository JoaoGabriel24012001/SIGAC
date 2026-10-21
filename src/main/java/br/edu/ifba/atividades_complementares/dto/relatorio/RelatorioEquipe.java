package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;
import java.util.UUID;

/**
 * Atuação de cada usuário institucional no período.
 *
 * As contagens partem do último registro de cada item: a plataforma guarda
 * quem decidiu por último sobre um comprovante ou uma atividade, e quem
 * concluiu cada etapa da submissão no ciclo atual.
 */
public record RelatorioEquipe(
        List<Linha> linhas,
        Linha total
) {

    public record Linha(
            UUID id,
            String nome,
            String perfil,
            String perfilDescricao,
            int preAnalises,
            int comprovantesConferidos,
            int comprovantesEncaminhados,
            int comprovantesRejeitados,
            int conferencias,
            int atividadesAprovadas,
            int atividadesRejeitadas,
            int atividadesDevolvidas,
            int correcoes,
            int analisesConcluidas,
            int analisesPendentes,
            int dispensas,
            int encerramentos
    ) {
        public int getComprovantes() {
            return comprovantesConferidos + comprovantesEncaminhados + comprovantesRejeitados;
        }

        public int getAtividades() {
            return atividadesAprovadas + atividadesRejeitadas + atividadesDevolvidas;
        }

        /** Soma das ações registradas no período (pendências não entram). */
        public int getTotalAcoes() {
            return preAnalises + getComprovantes() + conferencias + getAtividades()
                    + correcoes + analisesConcluidas + encerramentos;
        }

        public boolean isTotal() {
            return id == null;
        }
    }
}
