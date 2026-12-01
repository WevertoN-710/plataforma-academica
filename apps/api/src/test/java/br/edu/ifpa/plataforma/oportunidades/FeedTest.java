package br.edu.ifpa.plataforma.oportunidades;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Feed por compatibilidade (RF-NUC-11). O banco é compartilhado com as outras classes de
 * teste, então os projetos daqui usam as últimas competências da taxonomia (as outras
 * classes usam as primeiras) e as verificações olham só para os projetos de cada teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FeedTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void perfilABCEProjetoACDEResultamEm40PorCento() throws Exception {
        List<UUID> k = competencias(5); // A, B, C, D, E
        Conta autor = novoServidor();
        UUID projeto = publicar(autor, List.of(k.get(0), k.get(2), k.get(3), k.get(4)));
        Conta aluno = comPerfil(novoAluno(), List.of(k.get(0), k.get(1), k.get(2)));

        Map<String, Object> item = item(feed(aluno), projeto);

        assertThat(item.get("percentual")).isEqualTo(40);
        assertThat(JsonPath.<List<String>>read(item, "$.competenciasEmComum[*].id"))
                .containsExactlyInAnyOrder(k.get(0).toString(), k.get(2).toString());
        assertThat(JsonPath.<List<String>>read(item, "$.competencias[*].id")).hasSize(4);
        assertThat(item.get("tipo")).isEqualTo("PESQUISA");
    }

    @Test
    void ordenaPorCompatibilidadeDesempataPelaPublicacaoEExcluiZeroPorCento() throws Exception {
        List<UUID> k = competencias(6);
        Conta autor = novoServidor();
        UUID total = publicar(autor, List.of(k.get(0), k.get(1)));            // 2/2 = 100%
        UUID metadeAntigo = publicar(autor, List.of(k.get(0), k.get(5)));     // 1/3 = 33%
        UUID metadeNovo = publicar(autor, List.of(k.get(1), k.get(4)));       // 1/3 = 33%
        UUID nenhuma = publicar(autor, List.of(k.get(3)));                     // 0/3 = 0%
        Instant base = Instant.now().minus(1, ChronoUnit.DAYS);
        publicadoEm(total, base);
        publicadoEm(metadeAntigo, base.plusSeconds(60));
        publicadoEm(metadeNovo, base.plusSeconds(120));
        Conta aluno = comPerfil(novoAluno(), List.of(k.get(0), k.get(1)));

        String feed = feed(aluno);

        assertThat(idsEntre(feed, total, metadeAntigo, metadeNovo))
                .containsExactly(total, metadeNovo, metadeAntigo);
        assertThat(item(feed, total).get("percentual")).isEqualTo(100);
        assertThat(item(feed, metadeNovo).get("percentual")).isEqualTo(33);
        // Sem nenhuma competência em comum, fica de fora do feed, mas continua na lista geral.
        assertThat(idsEntre(feed, nenhuma)).isEmpty();
        assertThat(JsonPath.<List<Integer>>read(feed, "$.itens[*].percentual")).allMatch(p -> p > 0);
        assertThat(como(aluno, get("/api/v1/projetos/" + nenhuma)).getStatus()).isEqualTo(200);
        assertThat(JsonPath.<Boolean>read(feed, "$.semCompetencias")).isFalse();
    }

    @Test
    void excluiSolicitadosParticipadosEncerradosEComPrazoVencido() throws Exception {
        List<UUID> k = competencias(2);
        Conta autor = novoServidor();
        UUID disponivel = publicar(autor, k);
        UUID pendente = publicar(autor, k);
        UUID cancelado = publicar(autor, k);
        UUID participa = publicar(autor, k);
        UUID encerrado = publicar(autor, k);
        UUID vencido = publicar(autor, k);
        Conta aluno = comPerfil(novoAluno(), k);

        solicitar(aluno, pendente);
        UUID solicitacaoCancelada = solicitar(aluno, cancelado);
        assertThat(enviar(aluno, delete("/api/v1/solicitacoes/" + solicitacaoCancelada), "").getStatus())
                .isEqualTo(204);
        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + solicitar(aluno, participa) + "/aceite"), "")
                .getStatus()).isEqualTo(204);
        assertThat(enviar(autor, post("/api/v1/projetos/" + encerrado + "/encerramento"), "").getStatus())
                .isEqualTo(204);
        jdbc.sql("update nucleo.oportunidade set inscricoes_ate = ? where id = ?")
                .params(LocalDate.now().minusDays(2), vencido).update();

        String feed = feed(aluno);

        assertThat(idsEntre(feed, disponivel, pendente, cancelado, participa, encerrado, vencido))
                .containsExactly(disponivel);
        // Para outro aluno, os mesmos projetos abertos e em dia continuam sugeridos.
        assertThat(idsEntre(feed(comPerfil(novoAluno(), k)), disponivel, pendente, cancelado, participa))
                .containsExactlyInAnyOrder(disponivel, pendente, cancelado, participa);
    }

    @Test
    void perfilSemCompetenciasRecebeOrdemDePublicacaoComAviso() throws Exception {
        Conta autor = novoServidor();
        UUID antigo = publicar(autor, competencias(1));
        UUID novo = publicar(autor, competencias(2));
        Conta semPerfil = novoAluno();
        Conta semCompetencias = comPerfil(novoAluno(), List.of());

        for (Conta aluno : List.of(semPerfil, semCompetencias)) {
            String feed = feed(aluno);
            assertThat(JsonPath.<Boolean>read(feed, "$.semCompetencias")).isTrue();
            // Os dois acabaram de ser publicados: são os mais recentes de todo o banco.
            assertThat(JsonPath.<List<String>>read(feed, "$.itens[0:2].id"))
                    .containsExactly(novo.toString(), antigo.toString());
            assertThat(JsonPath.<List<Integer>>read(feed, "$.itens[*].percentual")).containsOnly(0);
            assertThat(JsonPath.<List<Object>>read(feed, "$.itens[0].competenciasEmComum")).isEmpty();
        }
    }

    @Test
    void noMaximo20Itens() throws Exception {
        Conta autor = novoServidor();
        // Uma competência do meio da taxonomia, para não empurrar para fora do feed os
        // projetos dos outros testes desta classe.
        List<UUID> doMeio = jdbc.sql("select id from nucleo.competencia order by nome desc offset 10 limit 1")
                .query(UUID.class).list();
        for (int i = 0; i < 21; i++) {
            publicar(autor, doMeio);
        }

        assertThat(JsonPath.<List<Object>>read(feed(novoAluno()), "$.itens")).hasSize(20);
    }

    @Test
    void servidorRecebe403ESemSessao401() throws Exception {
        assertThat(como(novoServidor(), get("/api/v1/feed")).getStatus()).isEqualTo(403);
        assertThat(como(null, get("/api/v1/feed")).getStatus()).isEqualTo(401);
    }

    // --- apoio ---

    private record Conta(UUID id, String matricula) {
    }

    private String feed(Conta aluno) throws Exception {
        var resposta = como(aluno, get("/api/v1/feed"));
        assertThat(resposta.getStatus()).as(corpo(resposta)).isEqualTo(200);
        return corpo(resposta);
    }

    private static Map<String, Object> item(String feed, UUID projeto) {
        List<Map<String, Object>> itens = JsonPath.read(feed, "$.itens[?(@.id == '" + projeto + "')]");
        assertThat(itens).as("projeto %s no feed", projeto).hasSize(1);
        return itens.getFirst();
    }

    /** Os ids do feed, na ordem do feed, só entre os informados. */
    private static List<UUID> idsEntre(String feed, UUID... projetos) {
        List<String> procurados = Arrays.stream(projetos).map(UUID::toString).toList();
        return JsonPath.<List<String>>read(feed, "$.itens[*].id").stream()
                .filter(procurados::contains).map(UUID::fromString).toList();
    }

    private void publicadoEm(UUID projeto, Instant quando) {
        jdbc.sql("update nucleo.oportunidade set criado_em = ? where id = ?")
                .params(Timestamp.from(quando), projeto).update();
    }

    private Conta novoAluno() {
        String matricula = "2024" + ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L);
        return inserir("ALUNO", matricula, matricula + "@aluno.ifpa.edu.br");
    }

    private Conta novoServidor() {
        return inserir("SERVIDOR", null, "servidor" + UUID.randomUUID().toString().substring(0, 8) + "@ifpa.edu.br");
    }

    // O hash não é usado: os testes entram com uma sessão de teste, sem login.
    private Conta inserir(String tipo, String matricula, String email) {
        UUID id = jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, matricula, email, senha_hash, status)
                        values (?, ?, ?, 'sem-login', 'ATIVA') returning id
                        """)
                .params(tipo, matricula, email)
                .query(UUID.class).single();
        return new Conta(id, matricula);
    }

    private Conta comPerfil(Conta conta, List<UUID> competencias) throws Exception {
        String curso = jdbc.sql("select id from nucleo.curso where nome = 'Bacharelado em Ciência da Computação'")
                .query(UUID.class).single().toString();
        assertThat(enviar(conta, put("/api/v1/me/perfil"),
                "{\"nomeExibicao\":\"Pessoa de teste\",\"cursoId\":\"" + curso + "\"}").getStatus()).isEqualTo(200);
        assertThat(enviar(conta, put("/api/v1/me/competencias"), "{\"competencias\":" + lista(competencias) + "}")
                .getStatus()).isEqualTo(200);
        return conta;
    }

    // As últimas da taxonomia: as outras classes de teste usam as primeiras.
    private List<UUID> competencias(int quantidade) {
        return jdbc.sql("select id from nucleo.competencia order by nome desc limit ?")
                .param(quantidade).query(UUID.class).list();
    }

    private UUID publicar(Conta autor, List<UUID> competencias) throws Exception {
        String json = """
                {"titulo":"Projeto do feed","descricao":"Projeto para o teste do feed.","modalidade":"PESQUISA",\
                "area":"Computação","vagas":2,"competencias":%s}""".formatted(lista(competencias));
        var resposta = enviar(autor, post("/api/v1/projetos"), json);
        assertThat(resposta.getStatus()).as(corpo(resposta)).isEqualTo(201);
        return UUID.fromString(JsonPath.read(corpo(resposta), "$.id"));
    }

    private UUID solicitar(Conta aluno, UUID projeto) throws Exception {
        var resposta = enviar(aluno, post("/api/v1/projetos/" + projeto + "/solicitacoes"), "{}");
        assertThat(resposta.getStatus()).as(corpo(resposta)).isEqualTo(201);
        return UUID.fromString(JsonPath.read(corpo(resposta), "$.id"));
    }

    private static String lista(List<UUID> ids) {
        return ids.stream().map(id -> "\"" + id + "\"").collect(Collectors.joining(",", "[", "]"));
    }

    private MockHttpServletResponse enviar(Conta conta, MockHttpServletRequestBuilder requisicao, String corpo)
            throws Exception {
        return como(conta, requisicao.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private MockHttpServletResponse como(Conta conta, MockHttpServletRequestBuilder requisicao) throws Exception {
        if (conta != null) {
            requisicao.with(user(conta.id().toString()));
        }
        return mvc.perform(requisicao).andReturn().getResponse();
    }

    private static String corpo(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString(StandardCharsets.UTF_8);
    }
}
