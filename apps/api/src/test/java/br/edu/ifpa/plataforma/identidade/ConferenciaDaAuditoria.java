package br.edu.ifpa.plataforma.identidade;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Inspeciona tudo o que os testes de uma classe gravaram na trilha de auditoria. */
final class ConferenciaDaAuditoria {

    private static final List<String> DETALHES_PERMITIDOS = List.of("tipoConta=ALUNO", "tipoConta=SERVIDOR",
            "motivo=CREDENCIAL", "motivo=BLOQUEIO");

    private ConferenciaDaAuditoria() {
    }

    static void nenhumDadoSensivel(JdbcClient jdbc) {
        // Lista fechada: qualquer detalhe novo precisa ser avaliado antes de entrar aqui.
        List<String> detalhes = jdbc.sql("""
                        select distinct d.key || '=' || d.value
                          from auditoria.evento_auditoria e, jsonb_each_text(e.detalhes) d
                        """)
                .query(String.class).list();
        assertThat(DETALHES_PERMITIDOS).containsAll(detalhes);

        // Nenhuma coluna do evento repete hash ou identificador guardado no módulo.
        List<Map<String, Object>> vazamentos = jdbc.sql("""
                        select e.* from auditoria.evento_auditoria e
                         where exists (select 1 from identidade.usuario u
                                        where position(u.senha_hash in e::text) > 0
                                           or position(u.email in e::text) > 0
                                           or position(u.matricula in e::text) > 0)
                            or exists (select 1 from identidade.cadastro_pendente c
                                        where position(c.token_hash in e::text) > 0
                                           or position(c.email in e::text) > 0
                                           or position(c.matricula in e::text) > 0)
                            or exists (select 1 from identidade.token_verificacao t
                                        where position(t.token_hash in e::text) > 0)
                        """)
                .query().listOfRows();
        assertThat(vazamentos).isEmpty();
    }

    static void naoContem(JdbcClient jdbc, String... valores) {
        for (String valor : valores) {
            Integer eventos = jdbc.sql("select count(*) from auditoria.evento_auditoria e where position(? in e::text) > 0")
                    .param(valor)
                    .query(Integer.class).single();
            assertThat(eventos).isZero();
        }
    }
}
