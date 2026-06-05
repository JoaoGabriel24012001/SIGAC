package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Persiste UMA linha da planilha em uma transação independente.
 *
 * Por que um bean separado? Métodos @Transactional só funcionam quando
 * chamados de FORA do bean (via proxy do Spring). Manter este método em
 * uma classe distinta garante que cada chamada abra de fato uma nova
 * transação. Com REQUIRES_NEW, uma linha que falha sofre rollback sozinha,
 * sem derrubar as demais linhas da importação.
 */
@Service
@RequiredArgsConstructor
public class ImportacaoDiscentePersistencia {

    private final DiscenteRepository discenteRepository;

    public enum Acao { NOVO, ATUALIZADO, IGNORADO }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Acao salvarOuAtualizar(String matricula, String nome, String email) {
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

            if (alterou) {
                discenteRepository.save(existente);
                return Acao.ATUALIZADO;
            }
            return Acao.IGNORADO;
        }

        // Novo discente: senha fica nula (será definida quando ele completar o cadastro)
        Discente novo = Discente.builder()
                .matricula(matricula)
                .nome(nome)
                .email(email)
                .build();
        discenteRepository.save(novo);
        return Acao.NOVO;
    }
}
