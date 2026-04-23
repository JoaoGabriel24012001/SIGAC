package br.edu.ifba.atividades_complementares.service;

import java.util.UUID;

import br.edu.ifba.atividades_complementares.dto.request.DiscidenteCadastroRequest;
import br.edu.ifba.atividades_complementares.dto.response.DiscenteResponse;

public interface DiscenteService {

    DiscenteResponse cadastrar(DiscidenteCadastroRequest request);

    DiscenteResponse buscarPorId(UUID id);

    DiscenteResponse buscarPorEmail(String email);

    DiscenteResponse buscarPorMatricula(String matricula);
}
