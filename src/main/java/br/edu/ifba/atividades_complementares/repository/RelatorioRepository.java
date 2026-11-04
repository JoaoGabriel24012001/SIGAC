package br.edu.ifba.atividades_complementares.repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import br.edu.ifba.atividades_complementares.model.AnaliseAvaliador;
import br.edu.ifba.atividades_complementares.model.BaremaCategoria;
import br.edu.ifba.atividades_complementares.model.BaremaTipoAtividade;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.model.RegistroAtividade;
import br.edu.ifba.atividades_complementares.model.enums.StatusSubmissao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Consultas dos relatórios.
 *
 * Ficam reunidas aqui, e não espalhadas pelos repositórios de cada
 * entidade, porque só os relatórios as usam: leem tudo de uma vez, com as
 * associações necessárias já carregadas, para que a montagem dos números
 * não dispare uma consulta por discente.
 *
 * Os períodos chegam sempre preenchidos (sem período, o serviço passa datas
 * extremas). Parâmetro nulo em "x IS NULL" costuma falhar no PostgreSQL por
 * falta de tipo, e assim a consulta fica uma só.
 */
@Repository
public class RelatorioRepository {

    @PersistenceContext
    private EntityManager em;

    // ────────────────────────────────────────────────────────────────────
    // Dados para a apuração
    // ────────────────────────────────────────────────────────────────────

    /** Todos os discentes, com o barema. */
    public List<Discente> discentes() {
        return em.createQuery("""
                SELECT d FROM Discente d
                LEFT JOIN FETCH d.barema
                """, Discente.class)
                .getResultList();
    }

    /**
     * Todas as atividades, com o tipo e a categoria (direta ou pela
     * subcategoria) — o necessário para a apuração do barema.
     */
    public List<RegistroAtividade> registrosComCategoria() {
        return em.createQuery("""
                SELECT r FROM RegistroAtividade r
                JOIN FETCH r.tipoAtividade t
                LEFT JOIN FETCH t.categoria
                LEFT JOIN FETCH t.subcategoria s
                LEFT JOIN FETCH s.categoria
                """, RegistroAtividade.class)
                .getResultList();
    }

    /**
     * Tipos de atividade vinculados a um barema, com categoria (direta ou
     * pela subcategoria) e unidade já carregadas.
     */
    public List<BaremaTipoAtividade> tiposDoBarema(UUID baremaId) {
        return em.createQuery("""
                SELECT bta FROM BaremaTipoAtividade bta
                JOIN FETCH bta.tipoAtividade t
                LEFT JOIN FETCH t.categoria
                LEFT JOIN FETCH t.subcategoria s
                LEFT JOIN FETCH s.categoria
                JOIN FETCH bta.unidade
                WHERE bta.id.baremaId = :baremaId
                """, BaremaTipoAtividade.class)
                .setParameter("baremaId", baremaId)
                .getResultList();
    }

    /** Categorias de todos os baremas, com o nome da categoria. */
    public List<BaremaCategoria> categoriasDosBaremas() {
        return em.createQuery("""
                SELECT bc FROM BaremaCategoria bc
                JOIN FETCH bc.categoria
                """, BaremaCategoria.class)
                .getResultList();
    }

    /** Participações em comissões de análise, com o avaliador. */
    public List<AnaliseAvaliador> participacoes() {
        return em.createQuery("""
                SELECT a FROM AnaliseAvaliador a
                JOIN FETCH a.avaliador
                """, AnaliseAvaliador.class)
                .getResultList();
    }

    // ────────────────────────────────────────────────────────────────────
    // Atuação da equipe (contagens por usuário no período)
    // ────────────────────────────────────────────────────────────────────

    /** Decisões sobre comprovantes, por usuário e situação resultante. */
    public List<Object[]> decisoesSobreComprovantes(LocalDateTime de, LocalDateTime ate) {
        return em.createQuery("""
                SELECT c.avaliadoPor.id, c.status, COUNT(c)
                FROM Comprovante c
                WHERE c.avaliadoPor IS NOT NULL
                  AND c.avaliadoEm >= :de AND c.avaliadoEm < :ate
                GROUP BY c.avaliadoPor.id, c.status
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList();
    }

    /** Decisões sobre atividades, por usuário e situação resultante. */
    public List<Object[]> decisoesSobreAtividades(LocalDateTime de, LocalDateTime ate) {
        return em.createQuery("""
                SELECT r.avaliadoPor.id, r.status, COUNT(r)
                FROM RegistroAtividade r
                WHERE r.avaliadoPor IS NOT NULL
                  AND r.avaliadoEm >= :de AND r.avaliadoEm < :ate
                GROUP BY r.avaliadoPor.id, r.status
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList();
    }

    /** Atividades corrigidas (tipo ou quantidade), por usuário. */
    public Map<UUID, Integer> correcoes(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT r.corrigidoPor.id, COUNT(r)
                FROM RegistroAtividade r
                WHERE r.corrigidoPor IS NOT NULL
                  AND r.corrigidoEm >= :de AND r.corrigidoEm < :ate
                GROUP BY r.corrigidoPor.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Pré-análises concluídas, por avaliador. */
    public Map<UUID, Integer> preAnalises(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT s.preAnalisePor.id, COUNT(s)
                FROM Submissao s
                WHERE s.preAnalisePor IS NOT NULL
                  AND s.preAnaliseEm >= :de AND s.preAnaliseEm < :ate
                GROUP BY s.preAnalisePor.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Conferências concluídas, por conferente. */
    public Map<UUID, Integer> conferencias(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT s.conferenciaPor.id, COUNT(s)
                FROM Submissao s
                WHERE s.conferenciaPor IS NOT NULL
                  AND s.conferenciaEm >= :de AND s.conferenciaEm < :ate
                GROUP BY s.conferenciaPor.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Avaliações finais encerradas (concluídas ou devolvidas), por avaliador. */
    public Map<UUID, Integer> encerramentos(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT s.analisadoPor.id, COUNT(s)
                FROM Submissao s
                WHERE s.analisadoPor IS NOT NULL
                  AND s.analisadoEm >= :de AND s.analisadoEm < :ate
                GROUP BY s.analisadoPor.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Análises concluídas na comissão, por avaliador. */
    public Map<UUID, Integer> analisesConcluidas(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT a.avaliador.id, COUNT(a)
                FROM AnaliseAvaliador a
                WHERE a.concluidaEm >= :de AND a.concluidaEm < :ate
                GROUP BY a.avaliador.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Dispensas da comissão, por avaliador dispensado. */
    public Map<UUID, Integer> dispensas(LocalDateTime de, LocalDateTime ate) {
        return contagem(em.createQuery("""
                SELECT a.avaliador.id, COUNT(a)
                FROM AnaliseAvaliador a
                WHERE a.dispensadoEm >= :de AND a.dispensadoEm < :ate
                GROUP BY a.avaliador.id
                """, Object[].class)
                .setParameter("de", de)
                .setParameter("ate", ate)
                .getResultList());
    }

    /** Análises ainda não concluídas em submissões que estão em análise. */
    public Map<UUID, Integer> analisesPendentes() {
        return contagem(em.createQuery("""
                SELECT a.avaliador.id, COUNT(a)
                FROM AnaliseAvaliador a
                WHERE a.concluidaEm IS NULL
                  AND a.dispensadoEm IS NULL
                  AND a.submissao.status = :emAnalise
                GROUP BY a.avaliador.id
                """, Object[].class)
                .setParameter("emAnalise", StatusSubmissao.EM_ANALISE)
                .getResultList());
    }

    // ────────────────────────────────────────────────────────────────────

    private static Map<UUID, Integer> contagem(List<Object[]> linhas) {
        Map<UUID, Integer> mapa = new HashMap<>();
        for (Object[] l : linhas) {
            mapa.put((UUID) l[0], ((Number) l[1]).intValue());
        }
        return mapa;
    }
}
