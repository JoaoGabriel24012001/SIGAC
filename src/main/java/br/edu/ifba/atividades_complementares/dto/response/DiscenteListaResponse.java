package br.edu.ifba.atividades_complementares.dto.response;

import br.edu.ifba.atividades_complementares.model.Discente;

import java.util.UUID;

/**
 * Usado na tela de gestão de discentes. Inclui o status do cadastro
 * (pré-cadastrado vs. completo), derivado da presença da senha, e o
 * identificador do barema, necessário para pré-selecionar o item no
 * seletor de alteração.
 */
public record DiscenteListaResponse(
        UUID id,
        String nome,
        String email,
        String matricula,
        String telefone,
        UUID baremaId,
        String baremaNome,
        boolean cadastroCompleto
) {
    public static DiscenteListaResponse de(Discente d) {
        return new DiscenteListaResponse(
                d.getId(),
                d.getNome(),
                d.getEmail(),
                d.getMatricula(),
                d.getTelefone(),
                d.getBarema() != null ? d.getBarema().getId() : null,
                d.getBarema() != null ? d.getBarema().getNome() : null,
                d.getSenhaHash() != null
        );
    }
}
