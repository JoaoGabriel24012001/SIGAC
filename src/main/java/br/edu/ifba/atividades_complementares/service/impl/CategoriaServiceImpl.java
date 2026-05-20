package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.CategoriaResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;

    @Override
    @Transactional
    public CategoriaResponse criar(CategoriaRequest request) {
        if (categoriaRepository.existsByNome(request.nome())) {
            throw new NegocioException("Já existe uma categoria com este nome.");
        }

        Categoria categoria = Categoria.builder()
                .nome(request.nome())
                .build();

        return CategoriaResponse.de(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional
    public CategoriaResponse atualizar(UUID id, CategoriaRequest request) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria", id.toString()));

        // Se o nome mudou, valida unicidade
        if (!categoria.getNome().equals(request.nome())
                && categoriaRepository.existsByNome(request.nome())) {
            throw new NegocioException("Já existe uma categoria com este nome.");
        }

        categoria.setNome(request.nome());
        return CategoriaResponse.de(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaResponse buscarPorId(UUID id) {
        return categoriaRepository.findById(id)
                .map(CategoriaResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarTodas() {
        return categoriaRepository.findAllByOrderByNomeAsc()
                .stream()
                .map(CategoriaResponse::de)
                .toList();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!categoriaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Categoria", id.toString());
        }
        try {
            categoriaRepository.deleteById(id);
        } catch (Exception ex) {
            throw new NegocioException(
                    "Não é possível excluir esta categoria pois ela está sendo usada em algum barema ou subcategoria."
            );
        }
    }
}
