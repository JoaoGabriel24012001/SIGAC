package br.edu.ifba.atividades_complementares.service;

import java.time.LocalDate;
import java.util.Optional;

import br.edu.ifba.atividades_complementares.dto.response.ParecerResponse;

/**
 * Conferência pública da autenticidade de um parecer.
 *
 * Exige duas informações impressas no documento: o código de verificação e a
 * data de emissão. Quem tem o papel tem as duas; quem não tem, precisaria
 * acertar ambas.
 */
public interface VerificacaoParecerService {

    /**
     * Devolve o parecer gravado quando código e data conferem.
     * Vazio quando o código não existe ou a data não corresponde — sem
     * distinguir os dois casos, para não revelar quais códigos existem.
     */
    Optional<ParecerResponse> verificar(String codigo, LocalDate dataEmissao);
}
