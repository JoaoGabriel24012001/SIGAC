package br.edu.ifba.atividades_complementares.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ArmazenamentoArquivoService {

    /**
     * Valida e grava o arquivo em disco.
     * @return o nome gerado pelo sistema (usado para recuperar depois).
     */
    String armazenar(MultipartFile arquivo);

    /** Recupera o arquivo para download. */
    Resource carregar(String nomeArmazenado);

    /** Remove o arquivo do disco. Não lança erro se ele já não existir. */
    void excluir(String nomeArmazenado);
}
