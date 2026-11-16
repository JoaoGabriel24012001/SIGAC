package br.edu.ifba.atividades_complementares;

import java.time.LocalDate;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaCategoriaId;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividadeId;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.Subcategoria;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.model.UnidadeTipoAtividade;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.base.BaseEntity;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;
import br.edu.ifba.atividades_complementares.model.enums.StatusRegistro;

/**
 * Objetos de domínio prontos para os testes unitários.
 *
 * Os testes não usam banco: as entidades são montadas em memória, já com
 * identificador, como se tivessem sido lidas do repositório.
 */
public final class Fabrica {

    private Fabrica() {
    }

    public static <T extends BaseEntity> T comId(T entidade) {
        entidade.setId(UUID.randomUUID());
        return entidade;
    }

    public static Categoria categoria(String nome) {
        return comId(Categoria.builder().nome(nome).build());
    }

    public static Subcategoria subcategoria(String nome, Categoria categoria) {
        return comId(Subcategoria.builder().nome(nome).categoria(categoria).build());
    }

    public static TipoAtividade tipo(String descricao, Categoria categoria) {
        return comId(TipoAtividade.builder().descricao(descricao).categoria(categoria).build());
    }

    public static TipoAtividade tipo(String descricao, Subcategoria subcategoria) {
        return comId(TipoAtividade.builder().descricao(descricao).subcategoria(subcategoria).build());
    }

    public static UnidadeTipoAtividade unidade(String descricao) {
        return comId(UnidadeTipoAtividade.builder().descricao(descricao).build());
    }

    public static Barema barema(int horasExigidas, int minimoCategorias) {
        return comId(Barema.builder()
                .nome("PPC 2024 — Bacharelado em Sistemas de Informação")
                .anoPpc((short) 2024)
                .horasTotaisExigidas(horasExigidas)
                .minimoCategorias(minimoCategorias)
                .build());
    }

    public static BaremaCategoria categoriaNoBarema(Barema barema, Categoria categoria, int teto, int ordem) {
        BaremaCategoria bc = BaremaCategoria.builder()
                .id(new BaremaCategoriaId(barema.getId(), categoria.getId()))
                .barema(barema)
                .categoria(categoria)
                .build();
        bc.setHorasMaximas(teto);
        bc.setOrdemExibicao(ordem);
        return bc;
    }

    public static BaremaTipoAtividade tipoNoBarema(Barema barema, TipoAtividade tipo, UnidadeTipoAtividade unidade,
                                                   int valorPorRegistro, int maxUtilizacoes, int ordem) {
        BaremaTipoAtividade bt = BaremaTipoAtividade.builder()
                .id(new BaremaTipoAtividadeId(barema.getId(), tipo.getId()))
                .barema(barema)
                .tipoAtividade(tipo)
                .build();
        bt.setUnidade(unidade);
        bt.setValorPorRegistro(valorPorRegistro);
        bt.setMaxUtilizacoes(maxUtilizacoes);
        bt.setMaximoTotal(valorPorRegistro * maxUtilizacoes);
        bt.setOrdemExibicao(ordem);
        return bt;
    }

    public static Discente discente(Barema barema) {
        return comId(Discente.builder()
                .nome("Ana Teixeira")
                .email("ana.teixeira@teste.invalid")
                .matricula("202411199001")
                .senhaHash("resumo-da-senha")
                .dataMatricula(LocalDate.of(2024, 2, 1))
                .barema(barema)
                .build());
    }

    public static RegistroAtividade registro(Discente discente, TipoAtividade tipo, int horas, StatusRegistro status) {
        return comId(RegistroAtividade.builder()
                .discente(discente)
                .barema(discente.getBarema())
                .tipoAtividade(tipo)
                .descricao("Atividade de " + tipo.getDescricao())
                .dataInicio(LocalDate.of(2025, 3, 10))
                .quantidadeUtilizacoes(1)
                .valorComputado(horas)
                .status(status)
                .build());
    }

    public static Usuario usuario(String nome, PerfilUsuario perfil) {
        return comId(Usuario.builder()
                .nome(nome)
                .email(nome.toLowerCase().replace(' ', '.') + "@ifba.edu.br")
                .senhaHash("resumo-da-senha")
                .perfil(perfil)
                .build());
    }
}
