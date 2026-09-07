package br.edu.ifba.atividades_complementares.dto.response;

/**
 * Um valor distinto encontrado na coluna "Matriz" da planilha e o resultado
 * da tentativa de casá-lo com o código de importação de algum barema.
 *
 * Serve para o coordenador enxergar, na tela de resultado, por que um barema
 * não foi vinculado — normalmente porque o valor da planilha difere do código
 * cadastrado no barema.
 */
public record MatrizEncontrada(
        String valor,
        String baremaNome,
        int quantidadeDiscentes
) {
    public boolean isVinculado() {
        return baremaNome != null;
    }
}
