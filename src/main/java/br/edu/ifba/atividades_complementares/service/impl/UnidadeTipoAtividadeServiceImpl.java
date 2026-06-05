package br.edu.ifba.atividades_complementares.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifba.atividades_complementares.dto.request.UnidadeTipoAtividadeRequest;
import br.edu.ifba.atividades_complementares.dto.response.UnidadeTipoAtividadeResponse;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.exception.RecursoNaoEncontradoException;
import br.edu.ifba.atividades_complementares.model.UnidadeTipoAtividade;
import br.edu.ifba.atividades_complementares.repository.BaremaTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.repository.UnidadeTipoAtividadeRepository;
import br.edu.ifba.atividades_complementares.service.UnidadeTipoAtividadeService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UnidadeTipoAtividadeServiceImpl implements UnidadeTipoAtividadeService {

    private final UnidadeTipoAtividadeRepository unidadeRepository;
    private final BaremaTipoAtividadeRepository baremaTipoAtividadeRepository;

    @Override
    @Transactional
    public UnidadeTipoAtividadeResponse criar(UnidadeTipoAtividadeRequest request) {
        if (unidadeRepository.existsByDescricao(request.descricao())) {
            throw new NegocioException("Já existe uma unidade com esta descrição.");
        }

        UnidadeTipoAtividade unidade = UnidadeTipoAtividade.builder()
                .descricao(request.descricao())
                .build();

        return UnidadeTipoAtividadeResponse.de(unidadeRepository.save(unidade));
    }

    @Override
    @Transactional
    public UnidadeTipoAtividadeResponse atualizar(UUID id, UnidadeTipoAtividadeRequest request) {
        UnidadeTipoAtividade unidade = unidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade", id.toString()));

        if (!unidade.getDescricao().equals(request.descricao())
                && unidadeRepository.existsByDescricao(request.descricao())) {
            throw new NegocioException("Já existe uma unidade com esta descrição.");
        }

        unidade.setDescricao(request.descricao());
        return UnidadeTipoAtividadeResponse.de(unidadeRepository.save(unidade));
    }

    @Override
    @Transactional(readOnly = true)
    public UnidadeTipoAtividadeResponse buscarPorId(UUID id) {
        return unidadeRepository.findById(id)
                .map(UnidadeTipoAtividadeResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade", id.toString()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UnidadeTipoAtividadeResponse> listarTodas() {
        return unidadeRepository.findAllByOrderByDescricaoAsc()
                .stream()
                .map(UnidadeTipoAtividadeResponse::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long contar() {
        return unidadeRepository.count();
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        if (!unidadeRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Unidade", id.toString());
        }

        if (baremaTipoAtividadeRepository.existsByUnidadeId(id)) {
            throw new NegocioException(
                    "Não é possível excluir esta unidade pois ela está sendo usada em vínculos de tipos de atividade em algum barema."
            );
        }

        unidadeRepository.deleteById(id);
    }
}
