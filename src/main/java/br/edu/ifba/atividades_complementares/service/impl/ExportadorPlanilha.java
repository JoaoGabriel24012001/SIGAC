package br.edu.ifba.atividades_complementares.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioCategorias;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioDiscentes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioEquipe;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioSubmissoes;
import br.edu.ifba.atividades_complementares.dto.relatorio.RelatorioTurmas;

/**
 * Gera as planilhas (.xlsx) dos relatórios.
 *
 * Cada planilha traz no topo o título, quem gerou, quando e com quais
 * filtros — sem isso, um arquivo encaminhado por e-mail perde o contexto.
 * Os números saem como números (somam e ordenam no Excel), e o cabeçalho
 * já vem congelado e com filtro.
 */
@Component
public class ExportadorPlanilha {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    public byte[] discentes(RelatorioDiscentes relatorio, List<String> filtros, String autor) {
        try (Planilha p = new Planilha("Discentes")) {
            p.titulo("Relatório de discentes — integralização das atividades complementares");
            p.contexto(filtros, autor);
            p.colunas(
                    new Coluna("Discente", 34), new Coluna("Matrícula", 16), new Coluna("E-mail", 32),
                    new Coluna("Turma de ingresso", 11), new Coluna("Barema", 34), new Coluna("Cadastro", 15),
                    new Coluna("Atividades", 11), new Coluna("Aprovadas", 11), new Coluna("Pendentes", 11),
                    new Coluna("Rejeitadas", 11), new Coluna("Horas registradas", 12),
                    new Coluna("Horas aprovadas", 12), new Coluna("Horas exigidas", 12),
                    new Coluna("Integralização", 13), new Coluna("Categorias pontuadas", 12),
                    new Coluna("Mínimo de categorias", 12), new Coluna("Barema cumprido", 11),
                    new Coluna("Situação da submissão", 24), new Coluna("Enviada em", 17),
                    new Coluna("Código do parecer", 18));

            for (RelatorioDiscentes.Linha l : relatorio.linhas()) {
                boolean b = l.isTemBarema();
                p.linha()
                        .texto(l.nome()).texto(l.matricula()).texto(l.email())
                        .texto(l.getTurmaRotulo()).texto(b ? l.baremaNome() : "Sem barema")
                        .texto(l.cadastroCompleto() ? "Completo" : "Pré-cadastrado")
                        .numero(l.atividades()).numero(l.aprovadas()).numero(l.emAnalise())
                        .numero(l.rejeitadas())
                        .numero(b ? l.horasRegistradas() : null)
                        .numero(b ? l.horasAprovadas() : null)
                        .numero(b ? l.horasExigidas() : null)
                        .percentual(b ? l.getPercentualAprovado() : null)
                        .numero(b ? l.categoriasAprovadas() : null)
                        .numero(b ? l.minimoCategorias() : null)
                        .texto(l.baremaCumprido() ? "Sim" : "Não")
                        .texto(l.situacaoDescricao()).dataHora(l.enviadaEm()).texto(l.codigoParecer());
            }
            p.observacao("Horas registradas: atividades não rejeitadas (inclusive as pendentes de análise). "
                    + "Horas aprovadas: apenas as aprovadas. Ambas respeitam o teto de cada categoria do barema.");
            return p.bytes();
        }
    }

    public byte[] submissoes(RelatorioSubmissoes relatorio, List<String> filtros, String autor) {
        try (Planilha p = new Planilha("Submissões")) {
            p.titulo("Relatório de submissões — andamento e responsáveis");
            p.contexto(filtros, autor);
            p.colunas(
                    new Coluna("Enviada em", 17), new Coluna("Discente", 34), new Coluna("Matrícula", 16),
                    new Coluna("Turma de ingresso", 11), new Coluna("Barema", 30), new Coluna("Situação", 22),
                    new Coluna("Horas no envio", 11), new Coluna("Categorias no envio", 11),
                    new Coluna("Atividades", 11), new Coluna("Pré-análise por", 26),
                    new Coluna("Pré-análise em", 17), new Coluna("Conferência por", 26),
                    new Coluna("Conferência em", 17), new Coluna("Comissão", 46),
                    new Coluna("Conclusões da comissão", 13), new Coluna("Encerrada por", 26),
                    new Coluna("Encerrada em", 17), new Coluna("Dias de tramitação", 12),
                    new Coluna("Dias na etapa atual", 12), new Coluna("Código do parecer", 18));

            for (RelatorioSubmissoes.Linha l : relatorio.linhas()) {
                String encerrada = l.encerradaPor() == null ? null
                        : l.encerradaPor() + (l.devolvidaNaConferencia() ? " (na conferência)" : "");
                p.linha()
                        .dataHora(l.enviadaEm()).texto(l.discenteNome()).texto(l.discenteMatricula())
                        .texto(l.getTurmaRotulo()).texto(l.baremaNome()).texto(l.statusDescricao())
                        .numero(l.horasNoEnvio()).numero(l.categoriasNoEnvio()).numero(l.totalAtividades())
                        .texto(l.preAnalisePor()).dataHora(l.preAnaliseEm())
                        .texto(l.conferenciaPor()).dataHora(l.conferenciaEm())
                        .texto(l.getComissaoResumo())
                        .texto(l.isComissaoFormada()
                                ? l.getComissaoConcluida() + " de " + l.getComissaoAtiva() : null)
                        .texto(encerrada).dataHora(l.encerradaEm())
                        .numero(l.diasTramitacao())
                        .numero(l.emAberto() ? l.diasNaEtapa() : null)
                        .texto(l.codigoParecer());
            }
            p.observacao("Cada submissão guarda o responsável pela etapa no ciclo atual. "
                    + "Quando uma submissão devolvida é reenviada, as etapas recomeçam.");
            return p.bytes();
        }
    }

    public byte[] categorias(RelatorioCategorias relatorio, List<String> filtros, String autor) {
        try (Planilha p = new Planilha("Categorias")) {
            p.titulo("Relatório por categoria — " + (relatorio.baremaNome() == null ? "" : relatorio.baremaNome()));
            p.contexto(filtros, autor);
            p.informacao("Discentes no recorte: " + relatorio.discentes()
                    + " | Atingiram o mínimo de " + relatorio.minimoCategorias()
                    + " categoria(s): " + relatorio.comMinimoAtingido());
            p.colunas(
                    new Coluna("Categoria", 44), new Coluna("Teto (h)", 9),
                    new Coluna("Discentes que pontuaram", 14), new Coluna("Índice", 10),
                    new Coluna("Discentes no teto", 11), new Coluna("Atividades registradas", 13),
                    new Coluna("Aprovadas", 11), new Coluna("Rejeitadas", 11), new Coluna("Pendentes", 11),
                    new Coluna("Taxa de aprovação", 12), new Coluna("Horas aproveitadas", 12),
                    new Coluna("Média por discente (h)", 13), new Coluna("Menor índice", 10),
                    new Coluna("Tipos no barema", 10), new Coluna("Tipos usados", 10),
                    new Coluna("Tipo mais usado", 50), new Coluna("Registros do tipo mais usado", 13));

            for (RelatorioCategorias.Linha l : relatorio.linhas()) {
                RelatorioCategorias.LinhaTipo top = l.tipoMaisUsado();
                p.linha()
                        .texto(l.categoria()).numero(l.teto()).numero(l.discentesComAprovada())
                        .percentual(l.getIndice()).numero(l.discentesNoTeto()).numero(l.atividades())
                        .numero(l.aprovadas()).numero(l.rejeitadas()).numero(l.emAnalise())
                        .percentual(l.isTemDecisoes() ? l.getTaxaAprovacao() : null)
                        .numero(l.horasAproveitadas()).numero(l.getMediaHoras())
                        .texto(l.menorIndice() ? "Sim" : "")
                        .numero(l.tiposNoBarema()).numero(l.tiposUsados())
                        .texto(top == null ? null : top.getNomeCompleto())
                        .numero(top == null ? null : top.registros());
            }
            p.observacao("Índice: parcela dos discentes do recorte que pontuaram na categoria com atividades aprovadas. "
                    + "Horas aproveitadas respeitam o teto da categoria para cada discente.");

            tiposDeAtividade(p, relatorio, filtros, autor);
            return p.bytes();
        }
    }

    /** Aba com o ranking de tipos, com os mesmos filtros da tela. */
    private static void tiposDeAtividade(Planilha p, RelatorioCategorias relatorio,
                                         List<String> filtros, String autor) {
        RelatorioCategorias.Tipos tipos = relatorio.tipos();
        p.novaAba("Tipos de atividade");
        p.titulo("Tipos de atividade mais usados — "
                + (relatorio.baremaNome() == null ? "" : relatorio.baremaNome()));
        p.contexto(filtros, autor);
        p.informacao("Tipos no barema: " + tipos.tiposNoBarema()
                + " | Usados no recorte: " + tipos.tiposUsados()
                + " | Nunca usados: " + tipos.getTiposSemUso()
                + " | Atividades registradas: " + tipos.registros());
        p.colunas(
                new Coluna("Posição geral", 9), new Coluna("Posição na categoria", 10),
                new Coluna("Categoria", 34), new Coluna("Subcategoria", 34), new Coluna("Tipo de atividade", 50),
                new Coluna("Unidade", 16), new Coluna("Horas por registro", 10), new Coluna("Máx. utilizações", 10),
                new Coluna("Registros", 10), new Coluna("Participação na categoria", 12),
                new Coluna("Utilizações", 10), new Coluna("Discentes", 10), new Coluna("Discentes no limite", 11),
                new Coluna("Aprovadas", 10), new Coluna("Pendentes", 10), new Coluna("Rejeitadas", 10),
                new Coluna("Taxa de aprovação", 11), new Coluna("Horas aprovadas", 11),
                new Coluna("Situação no barema", 18));

        for (RelatorioCategorias.LinhaTipo t : tipos.linhas()) {
            p.linha()
                    .numero(t.isSemUso() ? null : t.posicaoGeral())
                    .numero(t.isSemUso() ? null : t.posicaoNaCategoria())
                    .texto(t.categoria()).texto(t.subcategoria()).texto(t.descricao())
                    .texto(t.unidade())
                    .numero(t.noBarema() ? t.valorPorRegistro() : null)
                    .numero(t.noBarema() ? t.maxUtilizacoes() : null)
                    .numero(t.registros()).percentual(t.getParticipacaoNaCategoria())
                    .numero(t.utilizacoes()).numero(t.discentes()).numero(t.discentesNoLimite())
                    .numero(t.aprovadas()).numero(t.pendentes()).numero(t.rejeitadas())
                    .percentual(t.isTemDecisoes() ? t.getTaxaAprovacao() : null)
                    .numero(t.horasAprovadas())
                    .texto(t.noBarema() ? (t.isSemUso() ? "Nunca usado" : "Vinculado") : "Fora do barema");
        }
        p.observacao("Posição pelo número de atividades registradas (empates dividem a posição). "
                + "Horas aprovadas somam as atividades aprovadas antes do teto da categoria. "
                + "Discentes no limite: já usaram todas as utilizações permitidas para o tipo.");
    }

    public byte[] turmas(RelatorioTurmas relatorio, List<String> filtros, String autor) {
        try (Planilha p = new Planilha("Turmas")) {
            p.titulo("Relatório por turma de ingresso");
            p.contexto(filtros, autor);
            p.colunas(
                    new Coluna("Turma de ingresso", 16), new Coluna("Discentes", 11), new Coluna("Com barema", 11),
                    new Coluna("Sem atividades", 11), new Coluna("Com submissão", 11),
                    new Coluna("Em andamento", 11), new Coluna("Devolvidas", 11), new Coluna("Concluídas", 11),
                    new Coluna("Barema cumprido", 11), new Coluna("Cumprido (%)", 11),
                    new Coluna("Média de horas aprovadas", 14), new Coluna("Média de horas registradas", 14));

            for (RelatorioTurmas.Linha l : relatorio.linhas()) {
                linhaTurma(p.linha(), l);
            }
            linhaTurma(p.linhaTotal(), relatorio.total());
            p.observacao("A turma vem do início da matrícula (ano e período, padrão SUAP) ou, na falta dele, da data de matrícula. "
                    + "Médias calculadas sobre os discentes com barema.");
            return p.bytes();
        }
    }

    private static void linhaTurma(Planilha.Linha linha, RelatorioTurmas.Linha l) {
        linha.texto(l.getTurmaRotulo()).numero(l.discentes()).numero(l.comBarema())
                .numero(l.semAtividades()).numero(l.comSubmissao()).numero(l.emAberto())
                .numero(l.devolvidas()).numero(l.concluidas()).numero(l.baremaCumprido())
                .percentual(l.getPercentualCumprido()).numero(l.getMediaHorasAprovadas())
                .numero(l.getMediaHorasRegistradas());
    }

    public byte[] equipe(RelatorioEquipe relatorio, List<String> filtros, String autor) {
        try (Planilha p = new Planilha("Equipe")) {
            p.titulo("Relatório de atuação da equipe");
            p.contexto(filtros, autor);
            p.colunas(
                    new Coluna("Usuário", 32), new Coluna("Perfil", 13), new Coluna("Pré-análises", 11),
                    new Coluna("Comprovantes conferidos", 14), new Coluna("Encaminhados à conferência", 15),
                    new Coluna("Comprovantes rejeitados", 14), new Coluna("Conferências", 12),
                    new Coluna("Atividades aprovadas", 11), new Coluna("Atividades rejeitadas", 11),
                    new Coluna("Atividades devolvidas", 11), new Coluna("Correções", 11),
                    new Coluna("Análises concluídas (comissão)", 15), new Coluna("Análises pendentes", 11),
                    new Coluna("Dispensas", 10), new Coluna("Avaliações finais", 11),
                    new Coluna("Total de ações", 11));

            for (RelatorioEquipe.Linha l : relatorio.linhas()) {
                linhaEquipe(p.linha(), l);
            }
            linhaEquipe(p.linhaTotal(), relatorio.total());
            p.observacao("Contagens pelo último registro de cada item: quem decidiu por último sobre o comprovante "
                    + "ou a atividade e quem concluiu cada etapa no ciclo atual da submissão. "
                    + "Análises pendentes: submissões em análise aguardando a conclusão do avaliador (independe do período).");
            return p.bytes();
        }
    }

    private static void linhaEquipe(Planilha.Linha linha, RelatorioEquipe.Linha l) {
        linha.texto(l.nome()).texto(l.perfilDescricao()).numero(l.preAnalises())
                .numero(l.comprovantesConferidos()).numero(l.comprovantesEncaminhados())
                .numero(l.comprovantesRejeitados()).numero(l.conferencias())
                .numero(l.atividadesAprovadas()).numero(l.atividadesRejeitadas())
                .numero(l.atividadesDevolvidas()).numero(l.correcoes())
                .numero(l.analisesConcluidas()).numero(l.analisesPendentes())
                .numero(l.dispensas()).numero(l.encerramentos()).numero(l.getTotalAcoes());
    }

    // ════════════════════════════════════════════════════════════════════

    private record Coluna(String titulo, int largura) {
    }

    /** Monta uma aba: título, contexto, cabeçalho e linhas, nessa ordem. */
    private static final class Planilha implements AutoCloseable {

        private final XSSFWorkbook pasta = new XSSFWorkbook();
        private XSSFSheet aba;
        private final CellStyle titulo, informacao, cabecalho, texto, numero, percentual, dataHora,
                totalTexto, totalNumero, totalPercentual;
        private int proximaLinha = 0;
        private int linhaCabecalho = -1;
        private int quantidadeColunas = 0;
        private int ultimaLinhaDeDados = -1;

        Planilha(String nomeAba) {
            aba = pasta.createSheet(nomeAba);

            Font negrito = pasta.createFont();
            negrito.setBold(true);
            Font grande = pasta.createFont();
            grande.setBold(true);
            grande.setFontHeightInPoints((short) 13);
            Font cinza = pasta.createFont();
            cinza.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            cinza.setFontHeightInPoints((short) 9);

            titulo = pasta.createCellStyle();
            titulo.setFont(grande);

            informacao = pasta.createCellStyle();
            informacao.setFont(cinza);

            cabecalho = pasta.createCellStyle();
            cabecalho.setFont(negrito);
            cabecalho.setWrapText(true);
            cabecalho.setVerticalAlignment(VerticalAlignment.CENTER);
            cabecalho.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            cabecalho.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cabecalho.setBorderBottom(BorderStyle.THIN);

            texto = pasta.createCellStyle();
            texto.setVerticalAlignment(VerticalAlignment.TOP);

            numero = pasta.createCellStyle();
            numero.setDataFormat(pasta.createDataFormat().getFormat("0"));
            numero.setVerticalAlignment(VerticalAlignment.TOP);

            percentual = pasta.createCellStyle();
            percentual.setDataFormat(pasta.createDataFormat().getFormat("0%"));
            percentual.setVerticalAlignment(VerticalAlignment.TOP);

            dataHora = pasta.createCellStyle();
            dataHora.setDataFormat(pasta.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));
            dataHora.setAlignment(HorizontalAlignment.LEFT);
            dataHora.setVerticalAlignment(VerticalAlignment.TOP);

            totalTexto = pasta.createCellStyle();
            totalTexto.cloneStyleFrom(texto);
            totalTexto.setFont(negrito);
            totalTexto.setBorderTop(BorderStyle.THIN);

            totalNumero = pasta.createCellStyle();
            totalNumero.cloneStyleFrom(numero);
            totalNumero.setFont(negrito);
            totalNumero.setBorderTop(BorderStyle.THIN);

            totalPercentual = pasta.createCellStyle();
            totalPercentual.cloneStyleFrom(percentual);
            totalPercentual.setFont(negrito);
            totalPercentual.setBorderTop(BorderStyle.THIN);
        }

        void titulo(String valor) {
            celulaSolta(valor, titulo);
        }

        void informacao(String valor) {
            celulaSolta(valor, informacao);
        }

        /** Quem gerou, quando e com quais filtros. */
        void contexto(List<String> filtros, String autor) {
            informacao("SIGAC · IFBA Campus Vitória da Conquista — Bacharelado em Sistemas de Informação");
            informacao("Gerado em " + LocalDateTime.now().format(DATA_HORA)
                    + (autor == null || autor.isBlank() ? "" : " por " + autor));
            informacao(filtros.isEmpty()
                    ? "Filtros: nenhum (todos os registros)"
                    : "Filtros: " + String.join("; ", filtros));
        }

        void colunas(Coluna... colunas) {
            proximaLinha++;   // uma linha em branco antes da tabela
            linhaCabecalho = proximaLinha++;
            quantidadeColunas = colunas.length;
            Row row = aba.createRow(linhaCabecalho);
            row.setHeightInPoints(32);
            for (int i = 0; i < colunas.length; i++) {
                Cell c = row.createCell(i);
                c.setCellValue(colunas[i].titulo());
                c.setCellStyle(cabecalho);
                aba.setColumnWidth(i, colunas[i].largura() * 256);
            }
            aba.createFreezePane(1, linhaCabecalho + 1);

            // Impressa direto do Excel, a tabela cabe na largura de uma página deitada
            aba.getPrintSetup().setLandscape(true);
            aba.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
            aba.setFitToPage(true);
            aba.getPrintSetup().setFitWidth((short) 1);
            aba.getPrintSetup().setFitHeight((short) 0);
            // O cabeçalho da tabela se repete no topo de cada página impressa
            int linhaExcel = linhaCabecalho + 1;
            aba.setRepeatingRows(CellRangeAddress.valueOf(linhaExcel + ":" + linhaExcel));
        }

        Linha linha() {
            return new Linha(aba.createRow(proximaLinha++), false);
        }

        Linha linhaTotal() {
            return new Linha(aba.createRow(proximaLinha++), true);
        }

        void observacao(String valor) {
            proximaLinha++;
            informacao(valor);
        }

        /** Começa outra aba no mesmo arquivo; a anterior fica com seu filtro. */
        void novaAba(String nome) {
            fecharAba();
            aba = pasta.createSheet(nome);
            proximaLinha = 0;
            linhaCabecalho = -1;
            quantidadeColunas = 0;
            ultimaLinhaDeDados = -1;
        }

        private void fecharAba() {
            if (linhaCabecalho >= 0 && quantidadeColunas > 0) {
                int ultima = Math.max(linhaCabecalho, ultimaLinhaDeDados);
                aba.setAutoFilter(new CellRangeAddress(linhaCabecalho, ultima, 0, quantidadeColunas - 1));
            }
        }

        byte[] bytes() {
            fecharAba();
            try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
                pasta.write(saida);
                return saida.toByteArray();
            } catch (IOException ex) {
                throw new UncheckedIOException("Não foi possível gerar a planilha.", ex);
            }
        }

        @Override
        public void close() {
            try {
                pasta.close();
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        private void celulaSolta(String valor, CellStyle estilo) {
            Row row = aba.createRow(proximaLinha++);
            Cell c = row.createCell(0);
            c.setCellValue(valor);
            c.setCellStyle(estilo);
        }

        /** Escreve as células de uma linha da esquerda para a direita. */
        final class Linha {
            private final Row row;
            private final boolean total;
            private int coluna = 0;

            Linha(Row row, boolean total) {
                this.row = row;
                this.total = total;
                // A linha de total fica fora do filtro, para não ser ordenada junto
                if (!total) ultimaLinhaDeDados = row.getRowNum();
            }

            Linha texto(String valor) {
                Cell c = row.createCell(coluna++);
                if (valor != null) c.setCellValue(valor);
                c.setCellStyle(total ? totalTexto : texto);
                return this;
            }

            Linha numero(Number valor) {
                Cell c = row.createCell(coluna++);
                if (valor != null) c.setCellValue(valor.doubleValue());
                c.setCellStyle(total ? totalNumero : numero);
                return this;
            }

            /** Recebe de 0 a 100 e grava como fração, formatada em %. */
            Linha percentual(Integer valor) {
                Cell c = row.createCell(coluna++);
                if (valor != null) c.setCellValue(valor / 100.0);
                c.setCellStyle(total ? totalPercentual : percentual);
                return this;
            }

            Linha dataHora(LocalDateTime valor) {
                Cell c = row.createCell(coluna++);
                if (valor != null) c.setCellValue(valor);
                c.setCellStyle(dataHora);
                return this;
            }
        }
    }
}
