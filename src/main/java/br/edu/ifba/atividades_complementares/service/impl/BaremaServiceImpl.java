package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.request.BaremaRequest;
import br.edu.ifba.atividades_complementares.dto.response.BaremaResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.UsuarioRepository;
import br.edu.ifba.atividades_complementares.service.BaremaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BaremaServiceImpl implements BaremaService {

    private final BaremaRepository baremaRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public BaremaResponse criar(BaremaRequest request, UUID usuarioLogadoId) {
        if (baremaRepository.existsByAnoPpc(request.anoPpc())) {
            throw new NegocioException("Já existe um barema cadastrado para o ano " + request.anoPpc() + ".");
        }

        Usuario usuario = usuarioRepository.findById(usuarioLogadoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", usuarioLogadoId.toString()));

        Barema barema = Barema.builder()
                .nome(request.nome())
                .anoPpc(request.anoPpc())
                .horasTotaisExigidas(request.horasTotaisExigidas())
                .usuario(usuario)
                .build();

        return BaremaResponse.de(baremaRepository.save(barema));
    }

    @Override
    @Transactional
    public BaremaResponse atualizar(UUID id, BaremaRequest request) {
        Barema barema = baremaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", id.toString()));

        // Se o ano mudou, valida unicidade
        if (!barema.getAnoPpc().equals(request.anoPpc())
                && baremaRepository.existsByAnoPpc(request.anoPpc())) {
            throw new NegocioException("Já existe um barema cadastrado para o ano " + request.anoPpc() + ".");
        }

        barema.setNome(request.nome());
        barema.setAnoPpc(request.anoPpc());
        barema.setHorasTotaisExigidas(request.horasTotaisExigidas());

        return BaremaResponse.de(baremaRepository.save(barema));
    }

    @Override
    @Transactional(readOnly = true)
    public BaremaResponse buscarPorId(UUID id) {
        return baremaRepository.findById(id)
                .map(BaremaResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Barema", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BaremaResponse> listarTodos() {
        return baremaRepository.findAllByOrderByAnoPpcDesc()
                .stream()
                .map(BaremaResponse::de)
                .toList();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!baremaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Barema", id.toString());
        }
        try {
            baremaRepository.deleteById(id);
        } catch (Exception ex) {
            throw new NegocioException(
                    "Não é possível excluir este barema pois ele possui discentes vinculados ou configurações ativas."
            );
        }
    }
}
