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

        String codImportacao = normalizarCodigo(request.codImportacao());
        validarCodigoUnico(codImportacao, null);

        Usuario usuario = usuarioRepository.findById(usuarioLogadoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", usuarioLogadoId.toString()));

        Barema barema = Barema.builder()
                .nome(request.nome())
                .anoPpc(request.anoPpc())
                .horasTotaisExigidas(request.horasTotaisExigidas())
                .minimoCategorias(request.minimoCategorias())
                .codImportacao(codImportacao)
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

        String codImportacao = normalizarCodigo(request.codImportacao());
        validarCodigoUnico(codImportacao, id);

        barema.setNome(request.nome());
        barema.setAnoPpc(request.anoPpc());
        barema.setHorasTotaisExigidas(request.horasTotaisExigidas());
        barema.setMinimoCategorias(request.minimoCategorias());
        barema.setCodImportacao(codImportacao);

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

    /** Normaliza o código: trim e nulo se vazio (para não gravar string em branco). */
    private String normalizarCodigo(String cod) {
        if (cod == null) return null;
        String t = cod.trim();
        return t.isEmpty() ? null : t;
    }

    /**
     * Garante que o código de importação seja único entre baremas.
     * idAtual é ignorado na verificação (permite manter o próprio código ao editar).
     */
    private void validarCodigoUnico(String codImportacao, UUID idAtual) {
        if (codImportacao == null) return;
        baremaRepository.findByCodImportacao(codImportacao).ifPresent(existente -> {
            if (idAtual == null || !existente.getId().equals(idAtual)) {
                throw new NegocioException(
                        "Já existe um barema com este código de importação: \"" + codImportacao + "\"."
                );
            }
        });
    }
}
