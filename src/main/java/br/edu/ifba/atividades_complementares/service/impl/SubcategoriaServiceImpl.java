package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.SubcategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.SubcategoriaResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Subcategoria;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.SubcategoriaRepository;
import br.edu.ifba.atividades_complementares.service.SubcategoriaService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubcategoriaServiceImpl implements SubcategoriaService {

    private final SubcategoriaRepository subcategoriaRepository;
    private final CategoriaRepository categoriaRepository;

    @Override
    @Transactional
    public SubcategoriaResponse criar(SubcategoriaRequest request) {
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria", request.categoriaId().toString()));

        if (subcategoriaRepository.existsByCategoriaIdAndNome(request.categoriaId(), request.nome())) {
            throw new NegocioException("Já existe uma subcategoria com este nome nesta categoria.");
        }

        Subcategoria sub = Subcategoria.builder()
                .categoria(categoria)
                .nome(request.nome())
                .build();

        return SubcategoriaResponse.de(subcategoriaRepository.save(sub));
    }

    @Override
    @Transactional
    public SubcategoriaResponse atualizar(UUID id, SubcategoriaRequest request) {
        Subcategoria sub = subcategoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Subcategoria", id.toString()));

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Categoria", request.categoriaId().toString()));

        // Valida unicidade se nome ou categoria mudaram
        boolean mudouCategoria = !sub.getCategoria().getId().equals(request.categoriaId());
        boolean mudouNome = !sub.getNome().equals(request.nome());

        if ((mudouCategoria || mudouNome)
                && subcategoriaRepository.existsByCategoriaIdAndNome(request.categoriaId(), request.nome())) {
            throw new NegocioException("Já existe uma subcategoria com este nome nesta categoria.");
        }

        sub.setCategoria(categoria);
        sub.setNome(request.nome());

        return SubcategoriaResponse.de(subcategoriaRepository.save(sub));
    }

    @Override
    @Transactional(readOnly = true)
    public SubcategoriaResponse buscarPorId(UUID id) {
        return subcategoriaRepository.findById(id)
                .map(SubcategoriaResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Subcategoria", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoriaResponse> listarTodas() {
        return subcategoriaRepository.findAllByOrderByCategoria_NomeAscNomeAsc()
                .stream()
                .map(SubcategoriaResponse::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoriaResponse> listarPorCategoria(UUID categoriaId) {
        return subcategoriaRepository.findByCategoriaIdOrderByNomeAsc(categoriaId)
                .stream()
                .map(SubcategoriaResponse::de)
                .toList();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!subcategoriaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Subcategoria", id.toString());
        }
        try {
            subcategoriaRepository.deleteById(id);
        } catch (Exception ex) {
            throw new NegocioException(
                    "Não é possível excluir esta subcategoria pois ela está sendo usada em algum barema ou tipo de atividade."
            );
        }
    }
}
