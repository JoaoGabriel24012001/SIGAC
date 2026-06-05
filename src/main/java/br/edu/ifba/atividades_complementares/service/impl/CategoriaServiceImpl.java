package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.request.CategoriaRequest;
import br.edu.ifba.atividades_complementares.dto.response.CategoriaResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.repository.BaremaCategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.SubcategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.TipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.service.CategoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;
    private final TipoAtividadeRepository tipoAtividadeRepository;
    private final BaremaCategoriaRepository baremaCategoriaRepository;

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
    @Transactional(readOnly = true)
    public long contar() {
        return categoriaRepository.count();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!categoriaRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Categoria", id.toString());
        }

        // Bloquear se possui subcategorias filhas
        if (!subcategoriaRepository.findByCategoriaIdOrderByNomeAsc(id).isEmpty()) {
            throw new NegocioException(
                    "Não é possível excluir esta categoria pois ela possui subcategorias vinculadas. " +
                    "Exclua primeiro as subcategorias."
            );
        }

        // Bloquear se possui tipos de atividade diretamente vinculados
        if (!tipoAtividadeRepository.findByCategoriaIdOrderByDescricaoAsc(id).isEmpty()) {
            throw new NegocioException(
                    "Não é possível excluir esta categoria pois ela possui tipos de atividade vinculados. " +
                    "Exclua primeiro os tipos de atividade."
            );
        }

        // Bloquear se está vinculada a algum barema
        if (baremaCategoriaRepository.existsByCategoriaId(id)) {
            throw new NegocioException(
                    "Não é possível excluir esta categoria pois ela está vinculada a um ou mais baremas. " +
                    "Remova os vínculos antes de excluir."
            );
        }

        categoriaRepository.deleteById(id);
    }
}
