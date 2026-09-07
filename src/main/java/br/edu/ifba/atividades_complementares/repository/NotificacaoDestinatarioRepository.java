package br.edu.ifba.atividades_complementares.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import br.edu.ifba.atividades_complementares.model.Usuario;
import br.edu.ifba.atividades_complementares.model.enums.PerfilUsuario;

/**
 * Consulta os e-mails dos usuários institucionais que devem receber
 * notificações.
 *
 * É uma interface separada do UsuarioRepository de propósito: o Spring Data
 * permite mais de um repositório para a mesma entidade, e manter esta
 * consulta isolada evita misturar a responsabilidade de notificação com o
 * cadastro de usuários.
 */
public interface NotificacaoDestinatarioRepository extends Repository<Usuario, java.util.UUID> {

    @Query("""
            SELECT u.email FROM Usuario u
            WHERE u.perfil IN :perfis AND u.email IS NOT NULL
            """)
    List<String> buscarEmailsPorPerfis(@Param("perfis") List<PerfilUsuario> perfis);
}
