package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.relatorio.DetalheDiscente;
import br.edu.ifba.atividades_complementares.dto.relatorio.FiltroRelatorio;
import br.edu.ifba.atividades_complementares.dto.relatorio.OpcoesRelatorio;
import br.edu.ifba.atividades_complementares.dto.relatorio.PainelRelatorios;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioCategorias;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioDiscentes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioEquipe;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioSubmissoes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioTurmas;

/**
 * Relatórios para a coordenação e a comissão (RF17).
 *
 * Todos os números de integralização vêm do ApuradorBarema, a mesma regra
 * usada na análise e no parecer: o relatório nunca mostra um total que a
 * avaliação calcularia de outro jeito.
 */
public interface RelatorioService {

    /** Submissão em andamento parada na mesma etapa há mais dias que isso ganha destaque. */
    int DIAS_SEM_MOVIMENTACAO = 15;

    /** Visão geral do curso, com o agregado por barema. */
    PainelRelatorios painel();

    /** Situação de cada discente diante do barema. */
    RelatorioDiscentes discentes(FiltroRelatorio filtro);

    /** Detalhamento individual de um discente. */
    DetalheDiscente discente(UUID discenteId);

    /** Andamento das submissões e responsáveis por etapa. */
    RelatorioSubmissoes submissoes(FiltroRelatorio filtro);

    /** Aproveitamento por categoria de um barema. */
    RelatorioCategorias categorias(FiltroRelatorio filtro);

    /** Integralização por turma de ingresso. */
    RelatorioTurmas turmas(FiltroRelatorio filtro);

    /** Atuação dos usuários institucionais no período. */
    RelatorioEquipe equipe(FiltroRelatorio filtro);

    /** Itens das listas de seleção dos filtros. */
    OpcoesRelatorio opcoes();

    /** Os filtros aplicados, em texto, para a impressão e a planilha. */
    List<String> descreverFiltros(FiltroRelatorio filtro);
}
