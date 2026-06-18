package br.edu.ifba.atividades_complementares.service.impl;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.response.ResultadoImportacao;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.service.ImportacaoDiscentesService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ImportacaoDiscentesServiceImpl implements ImportacaoDiscentesService {

    // NOTA: este service NAO e @Transactional. Cada linha e persistida pelo
    // helper em uma transacao independente (REQUIRES_NEW), de modo que uma
    // linha com erro nao derrube as demais.
    private final ImportacaoDiscentePersistencia persistencia;
    private final BaremaRepository baremaRepository;

    private static final List<String> COL_MATRICULA = List.of("matricula", "matrícula");
    private static final List<String> COL_NOME = List.of("nome");
    private static final List<String> COL_EMAIL_ACAD = List.of("email academico", "e-mail academico", "email acadêmico", "e-mail acadêmico");
    private static final List<String> COL_EMAIL_PESS = List.of("email pessoal", "e-mail pessoal");
    private static final List<String> COL_MATRIZ = List.of("matriz");

    private static final List<String> MARCA_MODELO_1 = List.of("ano/periodo letivo", "ano/período letivo", "ano periodo letivo");
    private static final List<String> MARCA_MODELO_2 = List.of("cpf");

    @Override
    public ResultadoImportacao importar(MultipartFile arquivo) {
        validarArquivo(arquivo);

        ResultadoImportacao resultado = new ResultadoImportacao();

        try (InputStream is = arquivo.getInputStream();
             Workbook workbook = abrirWorkbook(arquivo.getOriginalFilename(), is)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getLastRowNum() < 1) {
                throw new NegocioException("Planilha vazia ou sem linhas de dados.");
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new NegocioException("A planilha não possui linha de cabeçalho na primeira linha.");
            }

            PlanilhaColunaMapper mapper = new PlanilhaColunaMapper(headerRow);
            int modelo = detectarModelo(mapper);
            resultado.setModeloDetectado(modelo);

            int idxMatricula = mapper.indiceDe(COL_MATRICULA);
            int idxNome = mapper.indiceDe(COL_NOME);
            int idxEmailAcad = mapper.indiceDe(COL_EMAIL_ACAD);
            int idxEmailPess = mapper.indiceDe(COL_EMAIL_PESS);
            int idxMatriz = mapper.indiceDe(COL_MATRIZ);

            // Mapa de códigos de importação -> id do barema (para casamento da Matriz).
            Map<String, UUID> baremasPorCodigo = montarMapaBaremas();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                processarLinha(row, i + 1, idxMatricula, idxNome, idxEmailAcad, idxEmailPess,
                        idxMatriz, baremasPorCodigo, mapper, resultado);
            }

        } catch (NegocioException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new NegocioException("Erro ao processar a planilha: " + ex.getMessage());
        }

        return resultado;
    }

    private void validarArquivo(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioException("Nenhum arquivo enviado.");
        }
        String nome = arquivo.getOriginalFilename();
        if (nome == null) {
            throw new NegocioException("Arquivo sem nome.");
        }
        String nomeLower = nome.toLowerCase();
        if (!nomeLower.endsWith(".xls") && !nomeLower.endsWith(".xlsx")) {
            throw new NegocioException("Formato não suportado. Envie um arquivo .xls ou .xlsx.");
        }
        if (arquivo.getSize() > 5 * 1024 * 1024) {
            throw new NegocioException("Arquivo muito grande (máximo 5 MB).");
        }
    }

    private Workbook abrirWorkbook(String nomeArquivo, InputStream is) throws Exception {
        if (nomeArquivo.toLowerCase().endsWith(".xlsx")) {
            return new XSSFWorkbook(is);
        }
        return new HSSFWorkbook(is);
    }

    private int detectarModelo(PlanilhaColunaMapper mapper) {
        if (!mapper.temColuna(COL_MATRICULA)) {
            throw new NegocioException("Coluna obrigatória \"Matrícula\" não encontrada na planilha.");
        }
        if (!mapper.temColuna(COL_NOME)) {
            throw new NegocioException("Coluna obrigatória \"Nome\" não encontrada na planilha.");
        }

        boolean ehModelo1 = mapper.temColuna(MARCA_MODELO_1);
        boolean ehModelo2 = mapper.temColuna(MARCA_MODELO_2);

        if (ehModelo1) return 1;
        if (ehModelo2) return 2;

        throw new NegocioException(
                "Não foi possível identificar o modelo da planilha. " +
                "Esperado: Modelo 1 (com Ano/Período Letivo) ou Modelo 2 (com CPF e Matriz)."
        );
    }

    /** Carrega os baremas que têm código de importação, indexados pelo código normalizado. */
    private Map<String, UUID> montarMapaBaremas() {
        Map<String, UUID> mapa = new HashMap<>();
        for (Barema b : baremaRepository.findAll()) {
            String cod = b.getCodImportacao();
            if (cod != null && !cod.isBlank()) {
                mapa.put(normalizarCodigo(cod), b.getId());
            }
        }
        return mapa;
    }

    private void processarLinha(Row row, int numeroLinha,
                                int idxMatricula, int idxNome,
                                int idxEmailAcad, int idxEmailPess,
                                int idxMatriz, Map<String, UUID> baremasPorCodigo,
                                PlanilhaColunaMapper mapper,
                                ResultadoImportacao resultado) {
        String matricula = mapper.lerString(row, idxMatricula);
        String nome = mapper.lerString(row, idxNome);

        String email = null;
        if (idxEmailAcad >= 0) {
            email = mapper.lerString(row, idxEmailAcad);
        }
        if (email == null && idxEmailPess >= 0) {
            email = mapper.lerString(row, idxEmailPess);
        }

        // Linha completamente vazia (comum no fim de planilhas exportadas):
        // ignora silenciosamente, sem contar como erro.
        if (matricula == null && nome == null && email == null) {
            return;
        }

        if (matricula == null) {
            resultado.registrarErro(numeroLinha, "—", "Matrícula vazia.");
            return;
        }
        if (nome == null) {
            resultado.registrarErro(numeroLinha, matricula, "Nome vazio.");
            return;
        }

        // Casamento do barema pela coluna "Matriz" (presente no Modelo 2).
        // Sem coluna Matriz, sem valor, ou sem barema correspondente => null.
        UUID baremaId = null;
        if (idxMatriz >= 0) {
            String matriz = mapper.lerString(row, idxMatriz);
            if (matriz != null) {
                baremaId = baremasPorCodigo.get(normalizarCodigo(matriz));
            }
        }

        try {
            var acao = persistencia.salvarOuAtualizar(matricula, nome, email, baremaId);
            switch (acao) {
                case NOVO -> resultado.setNovos(resultado.getNovos() + 1);
                case ATUALIZADO -> resultado.setAtualizados(resultado.getAtualizados() + 1);
                case IGNORADO -> resultado.setIgnorados(resultado.getIgnorados() + 1);
            }
        } catch (Exception ex) {
            resultado.registrarErro(numeroLinha, matricula, "Erro ao salvar: " + causaRaiz(ex));
        }
    }

    /** Normaliza para casamento tolerante: trim, minúsculas e espaços colapsados. */
    private String normalizarCodigo(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase().replaceAll("\\s+", " ");
    }

    /** Extrai a mensagem mais interna de uma cadeia de excecoes. */
    private String causaRaiz(Throwable ex) {
        Throwable atual = ex;
        while (atual.getCause() != null && atual.getCause() != atual) {
            atual = atual.getCause();
        }
        return atual.getMessage();
    }
}
