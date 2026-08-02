package br.edu.ifba.atividades_complementares.service.impl;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.response.ResultadoImportacao;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.service.ImportacaoDiscentesService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ImportacaoDiscentesServiceImpl implements ImportacaoDiscentesService {

    private final DiscenteRepository discenteRepository;

    // Aliases das colunas que sabemos ler.
    // Como o mapper já normaliza acentos/maiúsculas, escrevemos formas comuns.
    private static final List<String> COL_MATRICULA = List.of("matricula", "matrícula");
    private static final List<String> COL_NOME = List.of("nome");
    private static final List<String> COL_EMAIL_ACAD = List.of("email academico", "e-mail academico", "email acadêmico", "e-mail acadêmico");
    private static final List<String> COL_EMAIL_PESS = List.of("email pessoal", "e-mail pessoal");

    // Marcas para identificar cada modelo
    private static final List<String> MARCA_MODELO_1 = List.of("ano/periodo letivo", "ano/período letivo", "ano periodo letivo");
    private static final List<String> MARCA_MODELO_2 = List.of("cpf");

    @Override
    @Transactional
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

            // Itera as linhas (a partir da segunda — a primeira é cabeçalho)
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                processarLinha(row, i + 1, idxMatricula, idxNome, idxEmailAcad, idxEmailPess,
                        mapper, resultado);
            }

        } catch (NegocioException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new NegocioException("Erro ao processar a planilha: " + ex.getMessage());
        }

        return resultado;
    }

    // ────────────────────────────────────────────────────────────────────────
    // Validações de alto nível
    // ────────────────────────────────────────────────────────────────────────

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
        // Limite defensivo: 5 MB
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

    /**
     * Detecta se a planilha segue o Modelo 1 ou o Modelo 2.
     * Em ambos os modelos exigimos matrícula e nome.
     * A diferenciação é feita por colunas-marca exclusivas de cada modelo.
     */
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

    // ────────────────────────────────────────────────────────────────────────
    // Processamento de uma linha
    // ────────────────────────────────────────────────────────────────────────

    private void processarLinha(Row row, int numeroLinha,
                                int idxMatricula, int idxNome,
                                int idxEmailAcad, int idxEmailPess,
                                PlanilhaColunaMapper mapper,
                                ResultadoImportacao resultado) {
        String matricula = mapper.lerString(row, idxMatricula);
        String nome = mapper.lerString(row, idxNome);

        if (matricula == null) {
            resultado.registrarErro(numeroLinha, "—", "Matrícula vazia.");
            return;
        }
        if (nome == null) {
            resultado.registrarErro(numeroLinha, matricula, "Nome vazio.");
            return;
        }

        // E-mail acadêmico tem prioridade sobre o pessoal
        String email = null;
        if (idxEmailAcad >= 0) {
            email = mapper.lerString(row, idxEmailAcad);
        }
        if (email == null && idxEmailPess >= 0) {
            email = mapper.lerString(row, idxEmailPess);
        }

        try {
            Optional<Discente> existenteOpt = discenteRepository.findByMatricula(matricula);

            if (existenteOpt.isPresent()) {
                // Já existe: atualiza nome/email mas mantém senha
                Discente existente = existenteOpt.get();
                boolean alterou = false;

                if (!nome.equals(existente.getNome())) {
                    existente.setNome(nome);
                    alterou = true;
                }
                if (email != null && !email.equals(existente.getEmail())) {
                    existente.setEmail(email);
                    alterou = true;
                }

                if (alterou) {
                    discenteRepository.save(existente);
                    resultado.setAtualizados(resultado.getAtualizados() + 1);
                } else {
                    resultado.setIgnorados(resultado.getIgnorados() + 1);
                }
            } else {
                // Novo: cria sem senha (preenchida apenas quando o discente
                // concluir o próprio cadastro)
                Discente novo = Discente.builder()
                        .matricula(matricula)
                        .nome(nome)
                        .email(email)
                        .build();
                discenteRepository.save(novo);
                resultado.setNovos(resultado.getNovos() + 1);
            }
        } catch (Exception ex) {
            resultado.registrarErro(numeroLinha, matricula, "Erro ao salvar: " + ex.getMessage());
        }
    }
}
