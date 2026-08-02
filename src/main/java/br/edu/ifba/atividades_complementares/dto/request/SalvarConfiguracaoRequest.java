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
}
