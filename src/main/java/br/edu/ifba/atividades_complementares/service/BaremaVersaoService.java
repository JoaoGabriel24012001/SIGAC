package br.edu.ifba.atividades_complementares.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.response.BaremaSnapshot;
import br.edu.ifba.atividades_complementares.dto.response.UsoBarema;
import br.edu.ifba.atividades_complementares.dto.response.VersaoBaremaResponse;
import br.edu.ifba.atividades_complementares.model.Barema;

/**
 * Histórico de versões dos baremas (RF12).
 *
 * Alterações em barema que já tem atividades validadas são registradas:
 * a aplicação guarda as regras em vigor antes da primeira alteração e uma
 * nova versão a cada alteração seguinte. Assim sempre se sabe quais regras
 * valiam quando uma atividade foi validada.
 *
 * Uso, dentro da mesma transação da alteração:
 * <pre>
 *   BaremaSnapshot antes = versoes.capturar(barema);
 *   // ... altera o barema ...
 *   versoes.registrar(barema, antes, "Dados gerais alterados", usuarioId);
 * </pre>
 */
public interface BaremaVersaoService {

    /** Discentes, atividades e versão atual do barema. */
    UsoBarema uso(UUID baremaId);

    /** Regras atuais do barema, lidas do banco. */
    BaremaSnapshot regrasAtuais(Barema barema);

    /**
     * Regras do barema antes de uma alteração, quando ela precisará ser
     * registrada; nulo quando o barema não tem atividades validadas.
     */
    BaremaSnapshot capturar(Barema barema);

    /**
     * Registra a alteração no histórico, se as regras de fato mudaram.
     * Não faz nada quando {@code antes} é nulo.
     *
     * @return número da versão gravada com as regras novas
     */
    Optional<Integer> registrar(Barema barema, BaremaSnapshot antes, String descricao, UUID autorId);

    /** Versões do barema, da mais recente para a mais antiga. */
    List<VersaoBaremaResponse> historico(UUID baremaId);
}
