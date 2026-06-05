package br.edu.ifba.atividades_complementares.service.impl;

import br.edu.ifba.atividades_complementares.dto.request.TipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.TipoAtividadeResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.Categoria;
import br.edu.ifba.atividades_complementares.model.Subcategoria;
import br.edu.ifba.atividades_complementares.model.TipoAtividade;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.CategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.SubcategoriaRepository;
import br.edu.ifba.atividades_complementares.repository.TipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.service.TipoAtividadeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TipoAtividadeServiceImpl implements TipoAtividadeService {

    private final TipoAtividadeRepository tipoAtividadeRepository;
    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;

    @Override
    @Transactional
    public TipoAtividadeResponse criar(TipoAtividadeRequest request) {
        validarVinculoUnico(request);

        TipoAtividade tipo = TipoAtividade.builder()
                .descricao(request.descricao())
                .build();

        if (request.categoriaId() != null) {
            Categoria categoria = categoriaRepository.findById(request.categoriaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Categoria", request.categoriaId().toString()));
            tipo.setCategoria(categoria);
        } else {
            Subcategoria sub = subcategoriaRepository.findById(request.subcategoriaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Subcategoria", request.subcategoriaId().toString()));
            tipo.setSubcategoria(sub);
        }

        return TipoAtividadeResponse.de(tipoAtividadeRepository.save(tipo));
    }

    @Override
    @Transactional
    public TipoAtividadeResponse atualizar(UUID id, TipoAtividadeRequest request) {
        TipoAtividade tipo = tipoAtividadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tipo de atividade", id.toString()));

        validarVinculoUnico(request);

        tipo.setCategoria(null);
        tipo.setSubcategoria(null);

        if (request.categoriaId() != null) {
            Categoria categoria = categoriaRepository.findById(request.categoriaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Categoria", request.categoriaId().toString()));
            tipo.setCategoria(categoria);
        } else {
            Subcategoria sub = subcategoriaRepository.findById(request.subcategoriaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Subcategoria", request.subcategoriaId().toString()));
            tipo.setSubcategoria(sub);
        }

        tipo.setDescricao(request.descricao());
        return TipoAtividadeResponse.de(tipoAtividadeRepository.save(tipo));
    }

    @Override
    @Transactional(readOnly = true)
    public TipoAtividadeResponse buscarPorId(UUID id) {
        return tipoAtividadeRepository.findById(id)
                .map(TipoAtividadeResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tipo de atividade", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoAtividadeResponse> listarTodos() {
        return tipoAtividadeRepository.findAllByOrderByDescricaoAsc()
                .stream()
                .map(TipoAtividadeResponse::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long contar() {
        return tipoAtividadeRepository.count();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!tipoAtividadeRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Tipo de atividade", id.toString());
        }

        if (baremaTipoAtividadeRepository.existsByTipoAtividadeId(id)) {
            throw new NegocioException(
                    "Não é possível excluir este tipo de atividade pois ele está vinculado a um ou mais baremas. " +
                    "Remova os vínculos antes de excluir."
            );
        }

        tipoAtividadeRepository.deleteById(id);
    }

    private void validarVinculoUnico(TipoAtividadeRequest request) {
        boolean temCategoria = request.categoriaId() != null;
        boolean temSubcategoria = request.subcategoriaId() != null;

        if (temCategoria == temSubcategoria) {
            throw new NegocioException(
                    "O tipo de atividade deve estar vinculado a uma categoria OU subcategoria, nunca às duas ou a nenhuma."
            );
        }
    }
}
