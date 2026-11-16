package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Uma versão do histórico do barema, pronta para exibição (RF12).
 *
 * @param alteracoes o que mudou em relação à versão anterior; vazio na primeira
 */
public record VersaoBaremaResponse(
        int numero,
        String descricao,
        LocalDateTime registradaEm,
        String registradaPor,
        boolean atual,
        List<String> alteracoes,
        BaremaSnapshot regras
) {}
