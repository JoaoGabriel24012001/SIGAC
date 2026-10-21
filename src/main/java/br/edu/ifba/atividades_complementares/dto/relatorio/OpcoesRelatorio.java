package br.edu.ifba.atividades_complementares.dto.relatorio;

import java.util.List;

/** Itens das listas de seleção dos filtros. */
public record OpcoesRelatorio(
        List<Opcao> baremas,
        List<Opcao> turmas,
        List<Opcao> usuarios,
        List<Opcao> situacoes,
        List<Opcao> papeis,
        List<Opcao> perfis
) {
}
