package br.edu.ifba.atividades_complementares.dto.response;

/**
 * Quanto um barema está em uso, para decidir o que pode ser feito com ele.
 *
 * @param discentesVinculados   discentes que têm o barema atribuído
 * @param atividadesRegistradas atividades registradas sob o barema, em qualquer situação
 * @param atividadesValidadas   verdadeiro se alguma dessas atividades já foi aprovada
 * @param versaoAtual           número da versão mais recente no histórico; nulo se não há histórico
 */
public record UsoBarema(
        long discentesVinculados,
        long atividadesRegistradas,
        boolean atividadesValidadas,
        Integer versaoAtual
) {

    /**
     * Barema atribuído a discentes: alterações valem para todos eles, por
     * isso a aplicação pede confirmação antes de aplicá-las (RF12).
     */
    public boolean isEmUso() {
        return discentesVinculados > 0;
    }

    /** Alterações passam a ser registradas no histórico de versões (RF12). */
    public boolean isVersionado() {
        return atividadesValidadas;
    }

    /** Sem discentes nem atividades: pode ser excluído; do contrário, só inativado (RF13). */
    public boolean isExcluivel() {
        return discentesVinculados == 0 && atividadesRegistradas == 0;
    }
}
