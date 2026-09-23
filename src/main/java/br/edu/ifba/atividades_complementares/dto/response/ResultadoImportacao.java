package br.edu.ifba.atividades_complementares.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResultadoImportacao {

    /** Qual modelo de planilha foi detectado (1, 2 ou null em caso de falha) */
    private Integer modeloDetectado;

    /** Quantos discentes foram criados pela primeira vez */
    private int novos = 0;

    /** Quantos discentes existentes tiveram seus dados atualizados */
    private int atualizados = 0;

    /** Quantos foram ignorados por não ter alteração */
    private int ignorados = 0;

    /**
     * Linhas sem nenhum conteúdo, descartadas antes do processamento.
     * Planilhas exportadas costumam trazer muitas linhas apenas formatadas.
     */
    private int linhasVazias = 0;

     /**
     * Linhas em que a coluna de data de matrícula existia mas não trouxe
     * uma data legível. Esses discentes ficam sem a restrição de data.
     */
    private int semDataMatricula = 0;

    /** Quantas linhas falharam (e o motivo) */
    private final List<LinhaErroImportacao> erros = new ArrayList<>();

    /** Valores distintos da coluna "Matriz" e o barema correspondente */
    private final List<MatrizEncontrada> matrizes = new ArrayList<>();

    /** Linhas que de fato continham dados de discente */
    public int getTotalProcessado() {
        return novos + atualizados + ignorados + erros.size();
    }

    public int getTotalErros() {
        return erros.size();
    }

    public boolean isSucesso() {
        return erros.isEmpty();
    }

    /** Verdadeiro quando a planilha traz a coluna Matriz e algum valor foi lido. */
    public boolean isTemMatrizes() {
        return !matrizes.isEmpty();
    }

    /** Quantos valores de Matriz não corresponderam a nenhum barema. */
    public int getMatrizesSemBarema() {
        return (int) matrizes.stream().filter(m -> !m.isVinculado()).count();
    }

    public void registrarErro(int linha, String matricula, String motivo) {
        erros.add(new LinhaErroImportacao(linha, matricula, motivo));
    }
}
