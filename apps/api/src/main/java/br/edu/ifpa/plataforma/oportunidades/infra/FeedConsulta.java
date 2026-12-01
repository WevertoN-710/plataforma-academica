package br.edu.ifpa.plataforma.oportunidades.infra;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ranqueamento do feed: uma agregação que não corresponde a uma tabela, por isso
 * {@code JdbcClient} (ADR 0023). Lê só tabelas do próprio módulo; as competências do perfil
 * chegam por parâmetro, vindas da API pública de {@code perfil}.
 */
@Repository
public class FeedConsulta {

    /** Uma oportunidade candidata, com |P ∩ O| e |O|. */
    public record Candidata(UUID id, int emComum, int exigidas) {
    }

    // Abertas, com inscrições em dia, das quais a pessoa não participa (nem como autora) e
    // para as quais nunca pediu ingresso, em qualquer situação (RN-21).
    private static final String CANDIDATAS = """
            from nucleo.oportunidade o
            left join nucleo.oportunidade_competencia oc on oc.oportunidade_id = o.id
            where o.status = 'ABERTA'
              and (o.inscricoes_ate is null or o.inscricoes_ate >= :hoje)
              and not exists (select 1 from nucleo.participante pa
                              where pa.oportunidade_id = o.id and pa.usuario_id = :usuario)
              and not exists (select 1 from nucleo.solicitacao s
                              where s.oportunidade_id = o.id and s.solicitante_id = :usuario)
            group by o.id, o.criado_em
            """;

    private final JdbcClient jdbc;

    FeedConsulta(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * As mais compatíveis primeiro, pelo coeficiente de Jaccard; empates pela publicação
     * mais recente. Sem nenhuma competência em comum (0%), a oportunidade fica de fora; ela
     * continua na lista geral. Com o perfil vazio, todas, só pela publicação mais recente.
     */
    public List<Candidata> ranquear(UUID usuarioId, Set<UUID> doPerfil, LocalDate hoje, int limite) {
        if (doPerfil.isEmpty()) {
            return jdbc.sql("select o.id, 0 as em_comum, count(oc.competencia_id) as exigidas " + CANDIDATAS
                            + "order by o.criado_em desc, o.id limit :limite")
                    .param("hoje", hoje).param("usuario", usuarioId).param("limite", limite)
                    .query(FeedConsulta::candidata).list();
        }
        return jdbc.sql("""
                        select o.id,
                               count(oc.competencia_id) filter (where oc.competencia_id in (:perfil)) as em_comum,
                               count(oc.competencia_id) as exigidas
                        """ + CANDIDATAS + """
                        having count(oc.competencia_id) filter (where oc.competencia_id in (:perfil)) > 0
                        order by count(oc.competencia_id) filter (where oc.competencia_id in (:perfil))::numeric
                                 / nullif(:tamanho + count(oc.competencia_id)
                                          - count(oc.competencia_id) filter (where oc.competencia_id in (:perfil)), 0)
                                 desc nulls last,
                                 o.criado_em desc, o.id
                        limit :limite
                        """)
                .param("hoje", hoje).param("usuario", usuarioId).param("perfil", doPerfil)
                .param("tamanho", doPerfil.size()).param("limite", limite)
                .query(FeedConsulta::candidata).list();
    }

    private static Candidata candidata(ResultSet linha, int numero) throws SQLException {
        return new Candidata(linha.getObject("id", UUID.class), linha.getInt("em_comum"), linha.getInt("exigidas"));
    }
}
