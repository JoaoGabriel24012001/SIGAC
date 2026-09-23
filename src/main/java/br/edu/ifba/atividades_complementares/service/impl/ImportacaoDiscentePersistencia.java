package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Persiste UMA linha da planilha em uma transação independente.
 *
 * Por que um bean separado? Métodos @Transactional só funcionam quando
 * chamados de FORA do bean (via proxy do Spring). Manter este método em
 * uma classe distinta garante que cada chamada abra de fato uma nova
 * transação. Com REQUIRES_NEW, uma linha que falha sofre rollback sozinha,
 * sem derrubar as demais linhas da importação.
 *
 * Recebe baremaId (não a entidade) para que o barema seja carregado dentro
 * da transação desta classe, evitando problemas com entidades destacadas.
 */
@Service
@RequiredArgsConstructor
public class ImportacaoDiscentePersistencia {

    private final DiscenteRepository discenteRepository;
    private final BaremaRepository baremaRepository;

    public enum Acao { NOVO, ATUALIZADO, IGNORADO }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Acao salvarOuAtualizar(String matricula, String nome, String email,
                                  UUID baremaId, LocalDate dataMatricula) {
        Barema barema = (baremaId != null)
                ? baremaRepository.findById(baremaId).orElse(null)
                : null;

        Optional<Discente> existenteOpt = discenteRepository.findByMatricula(matricula);

        if (existenteOpt.isPresent()) {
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
            // Atualiza o barema apenas quando a planilha trouxe um casamento.
            // Se não casou (barema == null), mantém o barema já existente.
            if (barema != null) {
                UUID atualId = (existente.getBarema() != null) ? existente.getBarema().getId() : null;
                if (!barema.getId().equals(atualId)) {
                    existente.setBarema(barema);
                    alterou = true;
                }
            }
            // Mesma lógica para a data: só sobrescreve quando a planilha
            // informou. Uma exportação sem a coluna não apaga o que já existe.
            if (dataMatricula != null && !dataMatricula.equals(existente.getDataMatricula())) {
                existente.setDataMatricula(dataMatricula);
                alterou = true;
            }

            if (alterou) {
                discenteRepository.save(existente);
                return Acao.ATUALIZADO;
            }
            return Acao.IGNORADO;
        }

        // Novo discente: senha fica nula (definida quando ele concluir o cadastro).
        // O barema e a data de matrícula podem vir preenchidos ou nulos.
        Discente novo = Discente.builder()
                .matricula(matricula)
                .nome(nome)
                .email(email)
                .barema(barema)
                .dataMatricula(dataMatricula)
                .build();
        discenteRepository.save(novo);
        return Acao.NOVO;
    }
}
