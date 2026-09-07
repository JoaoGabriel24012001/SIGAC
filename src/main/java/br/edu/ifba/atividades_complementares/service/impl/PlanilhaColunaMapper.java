package br.edu.ifba.atividades_complementares.service.impl;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encontra colunas pelo nome (normalizado), permitindo que a planilha
 * tenha colunas em qualquer ordem. Tolera diferenças de acentuação,
 * caixa, espaços extras e pequenas variações de hífen.
 */
public class PlanilhaColunaMapper {

    private final Map<String, Integer> indices = new HashMap<>();

    public PlanilhaColunaMapper(Row headerRow) {
        if (headerRow == null) return;
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell cell = headerRow.getCell(i);
            if (cell == null) continue;
            String nome = normalizar(cell.getStringCellValue());
            if (!nome.isEmpty()) {
                indices.put(nome, i);
            }
        }
    }

    /**
     * Tenta encontrar o índice de uma coluna por uma lista de aliases.
     * Retorna -1 se nenhum alias foi encontrado.
     */
    public int indiceDe(List<String> aliases) {
        for (String alias : aliases) {
            Integer idx = indices.get(normalizar(alias));
            if (idx != null) return idx;
        }
        return -1;
    }

    public boolean temColuna(List<String> aliases) {
        return indiceDe(aliases) >= 0;
    }

    /**
     * Verdadeiro quando a linha não possui nenhum conteúdo em nenhuma coluna.
     *
     * Planilhas exportadas costumam trazer centenas de linhas apenas
     * formatadas, sem dado algum. Elas existem no arquivo — e por isso entram
     * na contagem de linhas — mas não devem ser processadas nem contadas como
     * erro.
     */
    public boolean linhaVazia(Row row) {
        if (row == null) return true;
        short primeira = row.getFirstCellNum();
        if (primeira < 0) return true;               // linha sem nenhuma célula
        for (int c = primeira; c < row.getLastCellNum(); c++) {
            if (lerString(row, c) != null) return false;
        }
        return true;
    }

    /**
     * Lê o valor de uma célula como string limpa.
     * Trata os casos: string, numérico (matrícula vem como número às vezes),
     * fórmula e blank.
     */
    public String lerString(Row row, int idx) {
        if (row == null || idx < 0) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;
        String valor = switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                double n = cell.getNumericCellValue();
                // Se for inteiro, formata sem casas decimais (matrícula 20241234567)
                if (n == Math.floor(n) && !Double.isInfinite(n)) yield String.valueOf((long) n);
                else yield String.valueOf(n);
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> {
                try {
                    if (cell.getCachedFormulaResultType() == CellType.NUMERIC) {
                        double n = cell.getNumericCellValue();
                        yield (n == Math.floor(n)) ? String.valueOf((long) n) : String.valueOf(n);
                    }
                    yield cell.getStringCellValue();
                } catch (Exception ex) {
                    yield null;
                }
            }
            default -> null;
        };
        if (valor == null) return null;
        valor = valor.trim();
        return valor.isEmpty() ? null : valor;
    }

    /**
     * Normaliza: remove acentos, converte para minúsculas, troca
     * múltiplos espaços por um só, remove hífens isolados.
     */
    private static String normalizar(String s) {
        if (s == null) return "";
        String semAcento = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return semAcento.toLowerCase()
                .replace("-", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
