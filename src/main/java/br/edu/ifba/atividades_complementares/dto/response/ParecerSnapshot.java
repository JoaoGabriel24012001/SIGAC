package br.edu.ifba.atividades_complementares.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cópia do parecer no instante da emissão, gravada em JSON na submissão.
 *
 * Existe porque o parecer é recalculado a partir do banco a cada consulta, e
 * um documento com código de autenticidade não pode mudar depois de emitido.
 * Se o discente enviar nova submissão e uma atividade antes aprovada for
 * reavaliada, a reimpressão sairia diferente do papel que a pessoa tem em
 * mãos — e a conferência perderia o sentido.
 *
 * As datas ficam como texto ISO. Assim a serialização não depende de módulos
 * de data do Jackson, e o formato gravado permanece legível mesmo que a
 * biblioteca mude de versão.
 */
public record ParecerSnapshot(
        String discenteNome,
        String discenteMatricula,
        String discenteEmail,
        String baremaNome,
        int horasExigidas,
        int minimoCategorias,
        int horasAproveitadas,
        int categoriasPontuadas,
        int totalAtividades,
        boolean requisitosAtendidos,
        List<String> pendencias,
        List<Categoria> categorias,
        String concluidoEm,
        String emitidoEm
) {

    public record Categoria(
            String nome,
            int horasComputadas,
            int horasAproveitadas,
            int horasMaximas,
            List<Atividade> atividades
    ) {}

    public record Atividade(
            String tipoDescricao,
            String descricao,
            String dataInicio,
            String dataFim,
            int quantidadeUtilizacoes,
            int valorComputado,
            boolean corrigido
    ) {}

    /** Converte o parecer calculado na cópia que será gravada. */
    public static ParecerSnapshot de(ParecerResponse p) {
        return new ParecerSnapshot(
                p.discenteNome(), p.discenteMatricula(), p.discenteEmail(), p.baremaNome(),
                p.horasExigidas(), p.minimoCategorias(),
                p.horasAproveitadas(), p.categoriasPontuadas(), p.totalAtividades(),
                p.requisitosAtendidos(),
                p.pendencias(),
                p.categorias().stream().map(c -> new Categoria(
                        c.nome(), c.horasComputadas(), c.horasAproveitadas(), c.horasMaximas(),
                        c.atividades().stream().map(at -> new Atividade(
                                at.tipoDescricao(), at.descricao(),
                                texto(at.dataInicio()), texto(at.dataFim()),
                                at.quantidadeUtilizacoes(), at.valorComputado(), at.corrigido()
                        )).toList()
                )).toList(),
                texto(p.concluidoEm()), texto(p.emitidoEm())
        );
    }

    /** Reconstrói o parecer a partir da cópia gravada. */
    public ParecerResponse paraResponse(String codigoVerificacao) {
        return new ParecerResponse(
                discenteNome, discenteMatricula, discenteEmail, baremaNome,
                horasExigidas, minimoCategorias,
                horasAproveitadas, categoriasPontuadas, totalAtividades,
                requisitosAtendidos,
                true,                       // gravado significa definitivo
                codigoVerificacao,
                pendencias == null ? List.of() : pendencias,
                categorias.stream().map(c -> new ParecerResponse.Categoria(
                        c.nome(), c.horasComputadas(), c.horasAproveitadas(), c.horasMaximas(),
                        c.atividades().stream().map(at -> new ParecerResponse.Atividade(
                                at.tipoDescricao(), at.descricao(),
                                data(at.dataInicio()), data(at.dataFim()),
                                at.quantidadeUtilizacoes(), at.valorComputado(), at.corrigido()
                        )).toList()
                )).toList(),
                dataHora(concluidoEm), dataHora(emitidoEm)
        );
    }

    private static String texto(LocalDate d) {
        return d == null ? null : d.toString();
    }

    private static String texto(LocalDateTime d) {
        return d == null ? null : d.toString();
    }

    private static LocalDate data(String s) {
        return (s == null || s.isBlank()) ? null : LocalDate.parse(s);
    }

    private static LocalDateTime dataHora(String s) {
        return (s == null || s.isBlank()) ? null : LocalDateTime.parse(s);
    }
}
