package br.edu.ifba.atividades_complementares.service.impl;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.DiscidenteCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.response.DiscenteResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import br.edu.ifba.atividades_complementares.service.DiscenteService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiscenteServiceImpl implements DiscenteService {

    private final DiscenteRepository discenteRepository;
    private final BaremaRepository baremaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public DiscenteResponse cadastrar(DiscidenteCadastroRequest request) {

        if (!request.senha().equals(request.confirmacaoSenha())) {
            throw new NegocioException("As senhas não conferem.");
        }

        if (discenteRepository.existsByEmail(request.email())) {
            throw new NegocioException("Já existe um cadastro com este email.");
        }

        if (discenteRepository.existsByMatricula(request.matricula())) {
            throw new NegocioException("Já existe um cadastro com esta matrícula.");
        }

        Barema barema = baremaRepository.findById(request.baremaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", request.baremaId().toString()));

        Discente discente = Discente.builder()
                .nome(request.nome())
                .email(request.email())
                .senhaHash(passwordEncoder.encode(request.senha()))
                .matricula(request.matricula())
                .telefone(request.telefone())
                .barema(barema)
                .build();

        return DiscenteResponse.de(discenteRepository.save(discente));
    }

    @Override
    @Transactional(readOnly = true)
    public DiscenteResponse buscarPorId(UUID id) {
        return discenteRepository.findById(id)
                .map(DiscenteResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public DiscenteResponse buscarPorEmail(String email) {
        return discenteRepository.findByEmail(email)
                .map(DiscenteResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", email));
    }

    @Override
    @Transactional(readOnly = true)
    public DiscenteResponse buscarPorMatricula(String matricula) {
        return discenteRepository.findByMatricula(matricula)
                .map(DiscenteResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Discente", matricula));
    }
}
