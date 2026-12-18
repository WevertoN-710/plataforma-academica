package br.edu.ifpa.plataforma.perfil;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A V7 sobre um banco vazio e sobre um banco no estado da V6, com perfis apontando para os
 * cursos genéricos. Cada caso usa um banco próprio no mesmo contêiner, migrado pelo Flyway
 * sem o Spring.
 */
class MigracaoCursosOficiaisTest {

    private static final Map<String, String> OFICIAIS = Map.ofEntries(
            Map.entry("204", "TECNICO_INTEGRADO|Edificações"),
            Map.entry("207", "TECNICO_INTEGRADO|Agrimensura"),
            Map.entry("210", "TECNICO_INTEGRADO|Eletrotécnica"),
            Map.entry("220", "TECNICO_INTEGRADO|Meio Ambiente"),
            Map.entry("229", "TECNICO_INTEGRADO|Informática"),
            Map.entry("035", "TECNICO_SUBSEQUENTE|Agropecuária"),
            Map.entry("108", "TECNICO_SUBSEQUENTE|Eletrotécnica"),
            Map.entry("109", "TECNICO_SUBSEQUENTE|Segurança do Trabalho"),
            Map.entry("111", "TECNICO_SUBSEQUENTE|Automação Industrial"),
            Map.entry("157", "TECNICO_SUBSEQUENTE|Aquicultura"),
            Map.entry("085", "SUPERIOR|Licenciatura em Ciências Biológicas"),
            Map.entry("325", "SUPERIOR|Tecnologia em Redes de Computadores"),
            Map.entry("344", "SUPERIOR|Engenharia de Pesca"),
            Map.entry("356", "SUPERIOR|Engenharia Sanitária e Ambiental"),
            Map.entry("383", "SUPERIOR|Bacharelado em Ciência da Computação"),
            Map.entry("503", "SUPERIOR|Licenciatura em Letras"));

    // Genérico da V5 → código do curso real em que ele se transforma.
    private static final Map<String, String> GENERICOS = Map.of(
            "Bacharelado em Ciência da Computação", "383",
            "Licenciatura (eixo Formação de Professores)", "085",
            "Engenharia (eixo Controle e Processos Industriais)", "356",
            "Técnico Integrado (eixo Informação e Comunicação)", "229",
            "Técnico Integrado (eixo Infraestrutura)", "204",
            "Técnico Integrado (eixo Controle e Processos Industriais)", "210",
            "Técnico Integrado (eixo Recursos Naturais)", "220");

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17"));
    private static int bancos;

    @BeforeAll
    static void subir() {
        POSTGRES.start();
    }

    @AfterAll
    static void descer() {
        POSTGRES.stop();
    }

    @Test
    void bancoVazioFicaComOs16CursosOficiais() {
        var banco = novoBanco();
        migrar(banco, null);

        assertThat(catalogo(banco)).isEqualTo(OFICIAIS);
    }

    @Test
    void bancoNaV6MantemOsIdsReapontaSobrasENaoDeixaPerfilSemCurso() {
        var banco = novoBanco();
        migrar(banco, "6");
        Map<String, UUID> idsDaV6 = new HashMap<>();
        banco.sql("select nome, id from nucleo.curso").query()
                .listOfRows().forEach(linha -> idsDaV6.put((String) linha.get("nome"), (UUID) linha.get("id")));
        assertThat(idsDaV6.keySet()).containsExactlyInAnyOrderElementsOf(GENERICOS.keySet());

        // Um perfil em cada curso da V6, um servidor sem curso e um curso que sobra: fora do
        // catálogo e sem correspondente.
        Map<UUID, String> perfilPorGenerico = new HashMap<>();
        idsDaV6.forEach((nome, id) -> perfilPorGenerico.put(perfil(banco, id), nome));
        UUID servidor = perfil(banco, null);
        UUID sobra = banco.sql("insert into nucleo.curso (nome, nivel) values ('Técnico Integrado (eixo Sobra)', "
                + "'TECNICO_INTEGRADO') returning id").query(UUID.class).single();
        UUID naSobra = perfil(banco, sobra);
        UUID sobraSuperior = banco.sql("insert into nucleo.curso (nome, nivel) values ('Superior (eixo Sobra)', "
                + "'SUPERIOR') returning id").query(UUID.class).single();
        UUID naSobraSuperior = perfil(banco, sobraSuperior);

        migrar(banco, null);

        assertThat(catalogo(banco)).isEqualTo(OFICIAIS);
        // O id de cada genérico agora é o curso real correspondente, e o perfil continua nele.
        idsDaV6.forEach((nome, id) -> assertThat(codigoDoCurso(banco, id)).as(nome).isEqualTo(GENERICOS.get(nome)));
        perfilPorGenerico.forEach((perfil, nome) ->
                assertThat(codigoDoPerfil(banco, perfil)).as(nome).isEqualTo(GENERICOS.get(nome)));
        // As sobras foram removidas, e os perfis passaram para um curso do mesmo nível.
        assertThat(banco.sql("select count(*) from nucleo.curso where id in (?, ?)").params(sobra, sobraSuperior)
                .query(Integer.class).single()).isZero();
        assertThat(codigoDoPerfil(banco, naSobra)).isEqualTo("204");
        assertThat(codigoDoPerfil(banco, naSobraSuperior)).isEqualTo("085");
        // Só o servidor continua sem curso; os outros 9 perfis têm um curso do catálogo (e a
        // chave estrangeira impede apontar para curso inexistente).
        assertThat(banco.sql("select usuario_id from nucleo.perfil where curso_id is null").query(UUID.class)
                .list()).containsExactly(servidor);
        assertThat(banco.sql("select count(*) from nucleo.perfil p join nucleo.curso c on c.id = p.curso_id")
                .query(Integer.class).single()).isEqualTo(9);
    }

    @Test
    void coordenacaoEmCursoQueSobraImpedeAMigracao() {
        var banco = novoBanco();
        migrar(banco, "6");
        UUID sobra = banco.sql("insert into nucleo.curso (nome, nivel) values ('Técnico Integrado (eixo Sobra)', "
                + "'TECNICO_INTEGRADO') returning id").query(UUID.class).single();
        UUID usuario = banco.sql("""
                        insert into identidade.usuario (tipo_conta, email, senha_hash, status)
                        values ('SERVIDOR', 'coordenacao@ifpa.edu.br', 'x', 'ATIVA') returning id""")
                .query(UUID.class).single();
        banco.sql("insert into identidade.papel_usuario (usuario_id, papel, curso_id) values (?, 'COORDENACAO', ?)")
                .params(usuario, sobra).update();

        assertThatThrownBy(() -> migrar(banco, null)).hasMessageContaining("fora do catálogo oficial");
        assertThat(banco.sql("select max(version) from flyway_schema_history where success").query(String.class)
                .single()).isEqualTo("6");
    }

    // --- apoio ---

    private static JdbcClient novoBanco() {
        String nome = "migracao_" + (++bancos);
        JdbcClient.create(fonte(POSTGRES.getDatabaseName())).sql("create database " + nome).update();
        return JdbcClient.create(fonte(nome));
    }

    private static PGSimpleDataSource fonte(String banco) {
        var fonte = new PGSimpleDataSource();
        fonte.setUrl("jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/" + banco);
        fonte.setUser(POSTGRES.getUsername());
        fonte.setPassword(POSTGRES.getPassword());
        return fonte;
    }

    private static String banco(JdbcClient banco) {
        return banco.sql("select current_database()").query(String.class).single();
    }

    private static void migrar(JdbcClient banco, String ate) {
        var configuracao = Flyway.configure().dataSource(fonte(banco(banco))).locations("classpath:db/migration");
        if (ate != null) {
            configuracao.target(ate);
        }
        configuracao.load().migrate();
    }

    private static Map<String, String> catalogo(JdbcClient banco) {
        Map<String, String> encontrados = new HashMap<>();
        banco.sql("select codigo, nivel, nome from nucleo.curso").query().listOfRows().forEach(linha ->
                encontrados.put((String) linha.get("codigo"), linha.get("nivel") + "|" + linha.get("nome")));
        return encontrados;
    }

    private static UUID perfil(JdbcClient banco, UUID cursoId) {
        UUID usuario = UUID.randomUUID();
        banco.sql("insert into nucleo.perfil (usuario_id, nome_exibicao, curso_id) values (?, 'Pessoa', ?)")
                .params(usuario, cursoId).update();
        return usuario;
    }

    private static String codigoDoCurso(JdbcClient banco, UUID cursoId) {
        return banco.sql("select codigo from nucleo.curso where id = ?").param(cursoId).query(String.class).single();
    }

    private static String codigoDoPerfil(JdbcClient banco, UUID usuarioId) {
        return banco.sql("""
                        select c.codigo from nucleo.perfil p join nucleo.curso c on c.id = p.curso_id
                         where p.usuario_id = ?""")
                .param(usuarioId).query(String.class).single();
    }
}
