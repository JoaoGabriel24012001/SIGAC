package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Andamento das submissões e quem atuou em cada etapa.
 *
 * A plataforma guarda, por submissão, o responsável pela etapa mais recente
 * de cada tipo. Quando uma submissão devolvida é reenviada, as etapas
 * recomeçam e os carimbos do ciclo anterior são substituídos.
 */
public record RelatorioSubmissoes(
        List<Linha> linhas,
        Resumo resumo
) {

    public record Linha(
            UUID id,
            UUID discenteId,
            String discenteNome,
            String discenteMatricula,
            String turma,
            String baremaNome,
            String status,
            String statusDescricao,
            boolean emAberto,
            LocalDateTime enviadaEm,
            int horasNoEnvio,
            int categoriasNoEnvio,
            int totalAtividades,
            String preAnalisePor,
            LocalDateTime preAnaliseEm,
            String conferenciaPor,
            LocalDateTime conferenciaEm,
            List<MembroComissao> comissao,
            String encerradaPor,
            LocalDateTime encerradaEm,
            boolean devolvidaNaConferencia,
            String codigoParecer,
            long diasTramitacao,
            LocalDateTime naEtapaDesde,
            long diasNaEtapa,
            boolean parada
    ) {
        public String getTurmaRotulo() {
            return FiltroRelatorio.rotuloTurma(turma);
        }

        public boolean isEmTriagem() {
            return "PRE_ANALISE".equals(status) || "EM_CONFERENCIA".equals(status);
        }

        public boolean isTemCodigo() {
            return codigoParecer != null && !codigoParecer.isBlank();
        }

        /** A comissão é formada quando alguém abre a análise pela primeira vez. */
        public boolean isComissaoFormada() {
            return !comissao.isEmpty();
        }

        /** Avaliadores que ainda respondem pela análise (não dispensados). */
        public int getComissaoAtiva() {
            return (int) comissao.stream().filter(m -> !m.isDispensado()).count();
        }

        public int getComissaoConcluida() {
            return (int) comissao.stream().filter(MembroComissao::isConcluida).count();
        }

        public List<String> getComissaoPendentes() {
            return comissao.stream().filter(MembroComissao::isPendente)
                    .map(MembroComissao::nome).toList();
        }

        /** Comissão em uma linha, para a planilha. */
        public String getComissaoResumo() {
            return comissao.stream()
                    .map(m -> m.nome() + " (" + m.getSituacao() + ")")
                    .collect(Collectors.joining("; "));
        }
    }

    public record Resumo(
            int total,
            int preAnalise,
            int conferencia,
            int analise,
            int devolvidas,
            int concluidas,
            int mediaDiasConclusao,
            int conclusoesNaMedia,
            int assinaturasPendentes
    ) {
        public int getEmAberto() {
            return preAnalise + conferencia + analise;
        }
    }
}
