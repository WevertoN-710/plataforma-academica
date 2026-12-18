package br.edu.ifpa.plataforma.perfil;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PerfilTest {

    private static final String BCC = "Bacharelado em Ciência da Computação";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    Perfis perfis;

    // --- criar e atualizar o próprio perfil ---

    @Test
    void alunoCriaEAtualizaOProprioPerfil() throws Exception {
        Conta aluno = novoAluno();
        assertThat(comoDono(aluno, get("/api/v1/me/perfil")).getStatus()).isEqualTo(404);
        assertThat(meJson(aluno)).containsEntry("perfilCompleto", false);

        var criado = salvarPerfil(aluno, Map.of("nomeExibicao", "  Ana Souza  ", "cursoId", curso(BCC).toString(),
                "periodo", " 3º semestre ", "apresentacao", "Gosto de dados."));
        assertThat(criado.getStatus()).isEqualTo(200);

        var alterado = salvarPerfil(aluno, Map.of("nomeExibicao", "Ana C. Souza", "cursoId", curso(BCC).toString(),
                "periodo", "4º semestre", "apresentacao", "   "));
        assertThat(alterado.getStatus()).isEqualTo(200);

        Map<String, Object> relido = json(comoDono(aluno, get("/api/v1/me/perfil")));
        assertThat(relido)
                .containsEntry("usuarioId", aluno.id().toString())
                .containsEntry("nomeExibicao", "Ana C. Souza")
                .containsEntry("periodo", "4º semestre")
                .containsEntry("apresentacao", null)
                .containsEntry("competencias", List.of());
        assertThat(JsonPath.<String>read(corpo(comoDono(aluno, get("/api/v1/me/perfil"))), "$.curso.nome"))
                .isEqualTo(BCC);
        assertThat(meJson(aluno)).containsEntry("perfilCompleto", true);
    }

    @Test
    void servidorCriaPerfilSemCurso() throws Exception {
        Conta servidor = novoServidor();

        var resposta = salvarPerfil(servidor, Map.of("nomeExibicao", "Prof. Carlos Lima"));

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(json(resposta)).containsEntry("curso", null);
    }

    @Test
    void servidorNaoInformaCurso() throws Exception {
        Conta servidor = novoServidor();

        var resposta = salvarPerfil(servidor, Map.of("nomeExibicao", "Prof. Carlos Lima",
                "cursoId", curso(BCC).toString()));

        assertThat(resposta.getStatus()).isEqualTo(422);
        assertThat(perfisGravados(servidor)).isZero();
    }

    @Test
    void alunoSemCursoRecebe422() throws Exception {
        Conta aluno = novoAluno();

        var resposta = salvarPerfil(aluno, Map.of("nomeExibicao", "Ana Souza"));

        assertThat(resposta.getStatus()).isEqualTo(422);
        assertThat(resposta.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(JsonPath.<String>read(corpo(resposta), "$.detail")).isEqualTo("Informe o seu curso.");
        assertThat(perfisGravados(aluno)).isZero();
    }

    @Test
    void cursoInexistenteRecebe422() throws Exception {
        Conta aluno = novoAluno();

        var resposta = salvarPerfil(aluno, Map.of("nomeExibicao", "Ana Souza",
                "cursoId", UUID.randomUUID().toString()));

        assertThat(resposta.getStatus()).isEqualTo(422);
    }

    @Test
    void apresentacaoCom501CaracteresRecebe422() throws Exception {
        Conta aluno = novoAluno();
        String limite = "a".repeat(500);

        assertThat(salvarPerfil(aluno, perfilDeAluno("Ana Souza", limite + "a")).getStatus()).isEqualTo(422);
        assertThat(perfisGravados(aluno)).isZero();
        assertThat(salvarPerfil(aluno, perfilDeAluno("Ana Souza", limite)).getStatus()).isEqualTo(200);
    }

    // Conta em caracteres, não em unidades UTF-16: 500 emojis cabem.
    @Test
    void limiteDaApresentacaoContaCaracteres() throws Exception {
        Conta aluno = novoAluno();

        assertThat(salvarPerfil(aluno, perfilDeAluno("Ana Souza", "🌱".repeat(500))).getStatus()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "A", "nulo\u0000no meio", "quebra\nde linha"})
    void nomeForaDasRegrasRecebe422(String nome) throws Exception {
        Conta aluno = novoAluno();

        assertThat(salvarPerfil(aluno, perfilDeAluno(nome, null)).getStatus()).isEqualTo(422);
    }

    @Test
    void nomeCom81CaracteresRecebe422() throws Exception {
        Conta aluno = novoAluno();

        assertThat(salvarPerfil(aluno, perfilDeAluno("a".repeat(81), null)).getStatus()).isEqualTo(422);
        assertThat(salvarPerfil(aluno, perfilDeAluno("a".repeat(80), null)).getStatus()).isEqualTo(200);
    }

    @Test
    void textoComHtmlEhDevolvidoComoTextoSemTransformacao() throws Exception {
        Conta aluno = novoAluno();
        String nome = "<b>Ana</b> & \"Bia\"";
        String apresentacao = "<script>alert('x')</script>\n<img src=x onerror=alert(1)>";

        salvarPerfil(aluno, perfilDeAluno(nome, apresentacao));

        Map<String, Object> proprio = json(comoDono(aluno, get("/api/v1/me/perfil")));
        assertThat(proprio).containsEntry("nomeExibicao", nome).containsEntry("apresentacao", apresentacao);
        Map<String, Object> publico = json(como(novoAluno(), get("/api/v1/perfis/" + aluno.id())));
        assertThat(publico).containsEntry("nomeExibicao", nome).containsEntry("apresentacao", apresentacao);
    }

    // --- competências ---

    @Test
    void definirCompetenciasSubstituiAListaInteira() throws Exception {
        Conta aluno = comPerfil(novoAluno());
        List<UUID> ids = competencias(5);

        assertThat(definirCompetencias(aluno, ids.subList(0, 3)).getStatus()).isEqualTo(200);
        var resposta = definirCompetencias(aluno, ids.subList(2, 5));

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(corpo(resposta), "$.competencias[*].id"))
                .containsExactlyInAnyOrderElementsOf(ids.subList(2, 5).stream().map(UUID::toString).toList());
        assertThat(competenciasGravadas(aluno)).containsExactlyInAnyOrderElementsOf(ids.subList(2, 5));
        assertThat(JsonPath.<List<String>>read(corpo(comoDono(aluno, get("/api/v1/me/perfil"))),
                "$.competencias[*].id")).hasSize(3);
    }

    @Test
    void quinzeCompetenciasSaoAceitasEDezesseisNao() throws Exception {
        Conta aluno = comPerfil(novoAluno());
        List<UUID> dezesseis = competencias(16);
        definirCompetencias(aluno, dezesseis.subList(0, 2));

        var acima = definirCompetencias(aluno, dezesseis);

        assertThat(acima.getStatus()).isEqualTo(422);
        assertThat(competenciasGravadas(aluno)).containsExactlyInAnyOrderElementsOf(dezesseis.subList(0, 2));
        assertThat(definirCompetencias(aluno, dezesseis.subList(0, 15)).getStatus()).isEqualTo(200);
        assertThat(competenciasGravadas(aluno)).hasSize(15);
    }

    @Test
    void idInexistenteNaoGravaNada() throws Exception {
        Conta aluno = comPerfil(novoAluno());
        List<UUID> ids = competencias(2);
        definirCompetencias(aluno, ids.subList(0, 1));

        var lista = new ArrayList<>(ids);
        lista.add(UUID.randomUUID());
        assertThat(definirCompetencias(aluno, lista).getStatus()).isEqualTo(422);

        assertThat(competenciasGravadas(aluno)).containsExactly(ids.getFirst());
    }

    @Test
    void idRepetidoNaoGravaNada() throws Exception {
        Conta aluno = comPerfil(novoAluno());
        UUID id = competencias(1).getFirst();

        assertThat(definirCompetencias(aluno, List.of(id, id)).getStatus()).isEqualTo(422);

        assertThat(competenciasGravadas(aluno)).isEmpty();
    }

    @Test
    void listaAusenteOuComNuloRecebe422() throws Exception {
        Conta aluno = comPerfil(novoAluno());

        assertThat(enviar(aluno, put("/api/v1/me/competencias"), "{}").getStatus()).isEqualTo(422);
        assertThat(enviar(aluno, put("/api/v1/me/competencias"), "{\"competencias\":[null]}").getStatus())
                .isEqualTo(422);
    }

    @Test
    void competenciasSemPerfilRecebem404() throws Exception {
        Conta aluno = novoAluno();

        assertThat(definirCompetencias(aluno, competencias(1)).getStatus()).isEqualTo(404);
    }

    // --- perfil de outra pessoa ---

    @Test
    void perfilDeOutraPessoaNaoTemMatriculaNemEmail() throws Exception {
        Conta aluno = comPerfil(novoAluno());
        definirCompetencias(aluno, competencias(2));
        Conta servidor = comPerfil(novoServidor());

        for (Conta dono : List.of(aluno, servidor)) {
            var resposta = como(novoAluno(), get("/api/v1/perfis/" + dono.id()));
            String json = corpo(resposta);

            assertThat(resposta.getStatus()).isEqualTo(200);
            assertThat(json).doesNotContain(dono.email()).doesNotContain("@");
            if (dono.matricula() != null) {
                assertThat(json).doesNotContain(dono.matricula());
            }
            assertThat(json(resposta).keySet())
                    .containsExactlyInAnyOrder("usuarioId", "nomeExibicao", "curso", "apresentacao", "competencias");
        }
    }

    @Test
    void perfilDoProprioUsuarioNaoTemMatriculaNemEmail() throws Exception {
        Conta aluno = comPerfil(novoAluno());

        String json = corpo(comoDono(aluno, get("/api/v1/me/perfil")));

        assertThat(json).doesNotContain(aluno.email()).doesNotContain(aluno.matricula());
    }

    @Test
    void perfilInexistenteOuDeContaInativaRecebe404() throws Exception {
        Conta leitor = novoAluno();
        Conta semPerfil = novoAluno();
        Conta suspensa = comPerfil(novoAluno());
        jdbc.sql("update identidade.usuario set status = 'SUSPENSA' where id = ?").param(suspensa.id()).update();

        for (String id : List.of(semPerfil.id().toString(), suspensa.id().toString(), UUID.randomUUID().toString(),
                "nao-e-um-uuid")) {
            var resposta = como(leitor, get("/api/v1/perfis/" + id));
            assertThat(resposta.getStatus()).as(id).isEqualTo(404);
        }
    }

    // --- autenticação ---

    @Test
    void semSessaoTodasAsRotasRespondem401() throws Exception {
        List<MockHttpServletRequestBuilder> rotas = List.of(
                get("/api/v1/me/perfil"),
                put("/api/v1/me/perfil").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeExibicao\":\"Ana\"}"),
                put("/api/v1/me/competencias").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"competencias\":[]}"),
                get("/api/v1/perfis/" + UUID.randomUUID()),
                get("/api/v1/competencias").param("busca", "java"),
                get("/api/v1/cursos"));

        for (MockHttpServletRequestBuilder rota : rotas) {
            assertThat(mvc.perform(rota).andReturn().getResponse().getStatus()).isEqualTo(401);
        }
    }

    @Test
    void contaSuspensaComSessaoAbertaNaoAlteraOPerfil() throws Exception {
        Conta aluno = novoAluno();
        jdbc.sql("update identidade.usuario set status = 'SUSPENSA' where id = ?").param(aluno.id()).update();

        assertThat(salvarPerfil(aluno, perfilDeAluno("Ana Souza", null)).getStatus()).isEqualTo(401);
        assertThat(perfisGravados(aluno)).isZero();
    }

    // --- catálogo ---

    @Test
    void buscaIgnoraMaiusculasEAcentos() throws Exception {
        Conta aluno = novoAluno();

        assertThat(nomesEncontrados(aluno, "JAVA")).contains("Java", "JavaScript");
        assertThat(nomesEncontrados(aluno, "estatistica")).containsExactly("Estatística");
        assertThat(nomesEncontrados(aluno, "  ANÁLISE de solo ")).containsExactly("Análise de solo");
        assertThat(nomesEncontrados(aluno, "redacao")).containsExactly("Redação científica");
    }

    @Test
    void buscaTrataCuringasComoTexto() throws Exception {
        Conta aluno = novoAluno();

        assertThat(nomesEncontrados(aluno, "%")).isEmpty();
        assertThat(nomesEncontrados(aluno, "_")).isEmpty();
    }

    @Test
    void buscaAgrupaPorAreaComNoMaximo50Itens() throws Exception {
        Conta aluno = novoAluno();

        String json = corpo(como(aluno, get("/api/v1/competencias")));

        List<String> areas = JsonPath.read(json, "$[*].area");
        assertThat(areas).hasSizeGreaterThanOrEqualTo(6).doesNotHaveDuplicates();
        assertThat(JsonPath.<List<String>>read(json, "$[*].competencias[*].id")).hasSize(50);
    }

    @Test
    void taxonomiaTemDe40A60ItensEmPeloMenos6Areas() {
        int itens = jdbc.sql("select count(*) from nucleo.competencia").query(Integer.class).single();
        int areas = jdbc.sql("select count(distinct area) from nucleo.competencia").query(Integer.class).single();

        assertThat(itens).isBetween(40, 60);
        assertThat(areas).isGreaterThanOrEqualTo(6);
    }

    @Test
    void listaOs16CursosOficiaisPorNivelENome() throws Exception {
        String json = corpo(como(novoAluno(), get("/api/v1/cursos")));

        assertThat(JsonPath.<List<String>>read(json, "$[*].nomeExibicao")).containsExactly(
                "Bacharelado em Ciência da Computação",
                "Engenharia de Pesca",
                "Engenharia Sanitária e Ambiental",
                "Licenciatura em Ciências Biológicas",
                "Licenciatura em Letras",
                "Tecnologia em Redes de Computadores",
                "Agrimensura (Técnico Integrado)",
                "Edificações (Técnico Integrado)",
                "Eletrotécnica (Técnico Integrado)",
                "Informática (Técnico Integrado)",
                "Meio Ambiente (Técnico Integrado)",
                "Agropecuária (Técnico Subsequente)",
                "Aquicultura (Técnico Subsequente)",
                "Automação Industrial (Técnico Subsequente)",
                "Eletrotécnica (Técnico Subsequente)",
                "Segurança do Trabalho (Técnico Subsequente)");
        // O código fica no banco, para a matrícula; a API não precisa dele.
        assertThat(json).doesNotContain("codigo");
    }

    @Test
    void cursoTecnicoApareceComONivelNoPerfilENoResumoDasSolicitacoes() throws Exception {
        Conta aluno = novoAluno();
        var dados = perfilDeAluno("Rui Pereira", null);
        dados.put("cursoId", cursoPorCodigo("108").toString());
        assertThat(salvarPerfil(aluno, dados).getStatus()).isEqualTo(200);

        String publico = corpo(como(novoAluno(), get("/api/v1/perfis/" + aluno.id())));
        assertThat(JsonPath.<String>read(publico, "$.curso.nome")).isEqualTo("Eletrotécnica");
        assertThat(JsonPath.<String>read(publico, "$.curso.nivel")).isEqualTo("TECNICO_SUBSEQUENTE");
        assertThat(JsonPath.<String>read(publico, "$.curso.nomeExibicao"))
                .isEqualTo("Eletrotécnica (Técnico Subsequente)");
        assertThat(perfis.resumos(List.of(aluno.id())).get(aluno.id()).curso())
                .isEqualTo("Eletrotécnica (Técnico Subsequente)");
    }

    // --- apoio ---

    private record Conta(UUID id, String matricula, String email) {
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
        return new Conta(id, matricula, email);
    }

    private Conta comPerfil(Conta conta) throws Exception {
        var dados = conta.matricula() == null
                ? Map.<String, Object>of("nomeExibicao", "Pessoa de teste")
                : perfilDeAluno("Pessoa de teste", "Apresentação de teste.");
        assertThat(salvarPerfil(conta, dados).getStatus()).isEqualTo(200);
        return conta;
    }

    private Map<String, Object> perfilDeAluno(String nome, String apresentacao) {
        var dados = new LinkedHashMap<String, Object>();
        dados.put("nomeExibicao", nome);
        dados.put("cursoId", curso(BCC).toString());
        dados.put("apresentacao", apresentacao);
        return dados;
    }

    private UUID cursoPorCodigo(String codigo) {
        return jdbc.sql("select id from nucleo.curso where codigo = ?").param(codigo).query(UUID.class).single();
    }

    private UUID curso(String nome) {
        return jdbc.sql("select id from nucleo.curso where nome = ?").param(nome).query(UUID.class).single();
    }

    private List<UUID> competencias(int quantidade) {
        return jdbc.sql("select id from nucleo.competencia order by nome limit ?")
                .param(quantidade).query(UUID.class).list();
    }

    private List<UUID> competenciasGravadas(Conta conta) {
        return jdbc.sql("select competencia_id from nucleo.perfil_competencia where usuario_id = ?")
                .param(conta.id()).query(UUID.class).list();
    }

    private int perfisGravados(Conta conta) {
        return jdbc.sql("select count(*) from nucleo.perfil where usuario_id = ?")
                .param(conta.id()).query(Integer.class).single();
    }

    private List<String> nomesEncontrados(Conta conta, String busca) throws Exception {
        return JsonPath.read(corpo(como(conta, get("/api/v1/competencias").param("busca", busca))),
                "$[*].competencias[*].nome");
    }

    private MockHttpServletResponse salvarPerfil(Conta conta, Map<String, Object> dados) throws Exception {
        return enviar(conta, put("/api/v1/me/perfil"), paraJson(dados));
    }

    private MockHttpServletResponse definirCompetencias(Conta conta, List<UUID> ids) throws Exception {
        String lista = String.join(",", ids.stream().map(id -> "\"" + id + "\"").toList());
        return enviar(conta, put("/api/v1/me/competencias"), "{\"competencias\":[" + lista + "]}");
    }

    private MockHttpServletResponse enviar(Conta conta, MockHttpServletRequestBuilder requisicao, String corpo)
            throws Exception {
        return como(conta, requisicao.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private Map<String, Object> meJson(Conta conta) throws Exception {
        return json(como(conta, get("/api/v1/me")));
    }

    private MockHttpServletResponse comoDono(Conta conta, MockHttpServletRequestBuilder requisicao) throws Exception {
        return como(conta, requisicao);
    }

    private MockHttpServletResponse como(Conta conta, MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao.with(user(conta.id().toString()))).andReturn().getResponse();
    }

    // Só textos e nulos, suficiente para os pedidos destes testes.
    private static String paraJson(Map<String, Object> dados) {
        var campos = new ArrayList<String>();
        dados.forEach((chave, valor) -> campos.add("\"" + chave + "\":" + (valor == null ? "null" : texto(valor))));
        return "{" + String.join(",", campos) + "}";
    }

    private static String texto(Object valor) {
        var json = new StringBuilder("\"");
        for (char c : valor.toString().toCharArray()) {
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                default -> {
                    if (c < 0x20) {
                        json.append("\\u%04x".formatted((int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        return json.append('"').toString();
    }

    private static Map<String, Object> json(MockHttpServletResponse resposta) throws Exception {
        return JsonPath.read(corpo(resposta), "$");
    }

    private static String corpo(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString(StandardCharsets.UTF_8);
    }
}
