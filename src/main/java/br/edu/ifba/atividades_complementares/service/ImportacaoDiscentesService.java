package br.edu.ifba.atividades_complementares.service;

import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.dto.response.ResultadoImportacao;

public interface ImportacaoDiscentesService {

    ResultadoImportacao importar(MultipartFile arquivo);
}
