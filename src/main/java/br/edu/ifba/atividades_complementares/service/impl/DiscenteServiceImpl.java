package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.DiscidenteCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.response.DiscenteListaResponse;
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

    /**
     * Conclui o cadastro de um discente previamente importado pela coordenação.
     *
     * O barema NÃO é escolhido pelo discente: ele é atribuído na importação
     * (casamento da coluna "Matriz" com o código do barema) ou definido pela
     * coordenação. Aqui apenas definimos nome, e-mail, telefone e senha,
     * preservando o barema existente.
     */
    @Override
    @Transactional
    public DiscenteResponse cadastrar(DiscidenteCadastroRequest request) {

        if (!request.senha().equals(request.confirmacaoSenha())) {
            throw new NegocioException("As senhas não conferem.");
        }

        // 1. A matrícula precisa ter sido importada previamente
        Discente discente = discenteRepository.findByMatricula(request.matricula())
                .orElseThrow(() -> new NegocioException(
                        "Matrícula não encontrada. Seu registro precisa ser importado pela " +
                        "coordenação antes de você concluir o cadastro."
                ));

        // 2. Cadastro já concluído? (senha já definida)
        if (discente.getSenhaHash() != null) {
            throw new NegocioException(
                    "Já existe um cadastro concluído para esta matrícula. Faça login."
            );
        }

        // 3. E-mail não pode estar em uso por outro discente
        discenteRepository.findByEmail(request.email()).ifPresent(outro -> {
            if (!outro.getId().equals(discente.getId())) {
                throw new NegocioException("Já existe um cadastro com este e-mail.");
            }
        });

        // 4. Completa o pré-cadastro (barema preservado)
        discente.setNome(request.nome());
        discente.setEmail(request.email());
        discente.setSenhaHash(passwordEncoder.encode(request.senha()));
        discente.setTelefone(request.telefone());

        return DiscenteResponse.de(discenteRepository.save(discente));
    }

    @Override
    @Transactional
    public String alterarBarema(UUID discenteId, UUID baremaId) {
        Discente discente = discenteRepository.findById(discenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Discente", discenteId.toString()));

        if (baremaId == null) {
            discente.setBarema(null);
        } else {
            Barema barema = baremaRepository.findById(baremaId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Barema", baremaId.toString()));
            // Barema inativo não recebe novos vínculos (RF13); quem já o tem, mantém
            boolean jaVinculado = discente.getBarema() != null
                    && discente.getBarema().getId().equals(baremaId);
            if (!barema.isAtivo() && !jaVinculado) {
                throw new NegocioException("O barema \"" + barema.getNome()
                        + "\" está inativo e não pode ser atribuído a novos discentes.");
            }
            discente.setBarema(barema);
        }

        discenteRepository.save(discente);
        return discente.getNome();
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

    @Override
    @Transactional(readOnly = true)
    public List<DiscenteListaResponse> listar(String termo) {
        String t = (termo == null) ? "" : termo.trim();
        return discenteRepository.buscarPorTermo(t)
                .stream()
                .map(DiscenteListaResponse::de)
                .toList();
    }
}
