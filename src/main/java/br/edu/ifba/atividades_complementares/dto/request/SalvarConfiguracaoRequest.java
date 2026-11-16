package br.edu.ifba.atividades_complementares.dto.request;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Configuração completa enviada pela tela de configurar barema em um único
 * salvamento. As subcategorias NÃO são enviadas: derivam dos tipos.
 */
@Getter
@Setter
@NoArgsConstructor
public class SalvarConfiguracaoRequest {

    private List<CategoriaConfigForm> categorias = new ArrayList<>();
    private List<TipoConfigForm> tipos = new ArrayList<>();

    /**
     * Confirmação de que o coordenador está ciente de que o barema está em
     * uso por discentes e de que a alteração vale para todos eles (RF12).
     */
    private boolean confirmarAlteracao;
}
