package br.edu.ifpa.plataforma.pesquisa;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ManterSolicitacoes;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProjetosTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ManterSolicitacoes manterSolicitacoes;

    @Autowired
    PlatformTransactionManager transacoes;

    // --- matriz de autorização: sem sessão, aluno, servidor autor, servidor não autor ---

    @Test
    void matrizDasRotasDeProjeto() throws Exception {
        Conta autor = novoServidor();
        Conta outroServidor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 2);
        String detalhe = "/api/v1/projetos/" + projeto;

        assertThat(status(null, get("/api/v1/projetos"))).isEqualTo(401);
        assertThat(status(aluno, get("/api/v1/projetos"))).isEqualTo(200);
        assertThat(status(autor, get("/api/v1/projetos"))).isEqualTo(200);
        assertThat(status(outroServidor, get("/api/v1/projetos"))).isEqualTo(200);

        assertThat(status(null, get(detalhe))).isEqualTo(401);
        assertThat(status(aluno, get(detalhe))).isEqualTo(200);
        assertThat(status(autor, get(detalhe))).isEqualTo(200);
        assertThat(status(outroServidor, get(detalhe))).isEqualTo(200);

        assertThat(enviar(null, post("/api/v1/projetos"), projetoJson(1, competencias(3))).getStatus())
                .isEqualTo(401);
        assertThat(enviar(aluno, post("/api/v1/projetos"), projetoJson(1, competencias(3))).getStatus())
                .isEqualTo(403);
        assertThat(enviar(outroServidor, post("/api/v1/projetos"), projetoJson(1, competencias(3))).getStatus())
                .isEqualTo(201);

        assertThat(status(null, get("/api/v1/me/projetos"))).isEqualTo(401);
        assertThat(status(aluno, get("/api/v1/me/projetos"))).isEqualTo(403);
        assertThat(status(autor, get("/api/v1/me/projetos"))).isEqualTo(200);
        assertThat(status(outroServidor, get("/api/v1/me/projetos"))).isEqualTo(200);

        assertThat(enviar(null, post(detalhe + "/solicitacoes"), "{}").getStatus()).isEqualTo(401);
        assertThat(enviar(autor, post(detalhe + "/solicitacoes"), "{}").getStatus()).isEqualTo(403);
        assertThat(enviar(outroServidor, post(detalhe + "/solicitacoes"), "{}").getStatus()).isEqualTo(403);
        assertThat(enviar(aluno, post(detalhe + "/solicitacoes"), "{}").getStatus()).isEqualTo(201);

        assertThat(status(null, get(detalhe + "/solicitacoes"))).isEqualTo(401);
        assertThat(status(aluno, get(detalhe + "/solicitacoes"))).isEqualTo(404);
        assertThat(status(outroServidor, get(detalhe + "/solicitacoes"))).isEqualTo(404);
        assertThat(status(autor, get(detalhe + "/solicitacoes"))).isEqualTo(200);

        assertThat(status(null, get(detalhe + "/equipe"))).isEqualTo(401);
        assertThat(status(aluno, get(detalhe + "/equipe"))).isEqualTo(404);
        assertThat(status(outroServidor, get(detalhe + "/equipe"))).isEqualTo(404);
        assertThat(status(autor, get(detalhe + "/equipe"))).isEqualTo(200);

        assertThat(status(null, get("/api/v1/me/solicitacoes"))).isEqualTo(401);
        assertThat(status(aluno, get("/api/v1/me/solicitacoes"))).isEqualTo(200);
        assertThat(status(autor, get("/api/v1/me/solicitacoes"))).isEqualTo(403);
        assertThat(status(outroServidor, get("/api/v1/me/solicitacoes"))).isEqualTo(403);

        // Encerrar por último: depois disso, o projeto não aceita solicitações.
        assertThat(enviar(null, post(detalhe + "/encerramento"), "").getStatus()).isEqualTo(401);
        assertThat(enviar(aluno, post(detalhe + "/encerramento"), "").getStatus()).isEqualTo(404);
        assertThat(enviar(outroServidor, post(detalhe + "/encerramento"), "").getStatus()).isEqualTo(404);
        assertThat(enviar(autor, post(detalhe + "/encerramento"), "").getStatus()).isEqualTo(204);
        assertThat(statusDoProjeto(projeto)).isEqualTo("ENCERRADA");
    }

    @Test
    void matrizDasRotasDeSolicitacao() throws Exception {
        Conta autor = novoServidor();
        Conta outroServidor = novoServidor();
        Conta aluno = novoAluno();
        Conta outroAluno = novoAluno();
        UUID projeto = publicar(autor, 5);
        UUID paraCancelar = solicitar(aluno, projeto);

        for (Conta estranho : new Conta[]{null, autor, outroServidor, outroAluno}) {
            int esperado = estranho == null ? 401 : 404;
            assertThat(enviar(estranho, delete("/api/v1/solicitacoes/" + paraCancelar), "").getStatus())
                    .as("cancelar como %s", estranho).isEqualTo(esperado);
        }
        assertThat(enviar(aluno, delete("/api/v1/solicitacoes/" + paraCancelar), "").getStatus()).isEqualTo(204);

        UUID paraAceitar = solicitar(aluno, projeto);
        for (Conta estranho : new Conta[]{null, aluno, outroServidor, outroAluno}) {
            int esperado = estranho == null ? 401 : 404;
            assertThat(enviar(estranho, post("/api/v1/solicitacoes/" + paraAceitar + "/aceite"), "").getStatus())
                    .as("aceitar como %s", estranho).isEqualTo(esperado);
            assertThat(enviar(estranho, post("/api/v1/solicitacoes/" + paraAceitar + "/recusa"), "").getStatus())
                    .as("recusar como %s", estranho).isEqualTo(esperado);
        }
        assertThat(statusDaSolicitacao(paraAceitar)).isEqualTo("PENDENTE");
        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + paraAceitar + "/aceite"), "").getStatus())
                .isEqualTo(204);

        UUID paraRecusar = solicitar(outroAluno, projeto);
        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + paraRecusar + "/recusa"), "").getStatus())
                .isEqualTo(204);
        assertThat(statusDaSolicitacao(paraRecusar)).isEqualTo("RECUSADA");
    }

    @Test
    void idQueNaoEUuidRecebe404() throws Exception {
        Conta autor = novoServidor();

        assertThat(status(autor, get("/api/v1/projetos/nao-e-uuid"))).isEqualTo(404);
        assertThat(status(autor, get("/api/v1/projetos/" + UUID.randomUUID()))).isEqualTo(404);
        assertThat(enviar(autor, post("/api/v1/solicitacoes/nao-e-uuid/aceite"), "").getStatus()).isEqualTo(404);
        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + UUID.randomUUID() + "/aceite"), "").getStatus())
                .isEqualTo(404);
    }

    // --- publicação ---

    @Test
    void servidorPublicaEEntraNaEquipeComoAutor() throws Exception {
        Conta autor = comPerfil(novoServidor(), List.of());
        List<UUID> exigidas = competencias(3);

        var resposta = enviar(autor, post("/api/v1/projetos"), projetoJson(2, exigidas));

        assertThat(resposta.getStatus()).isEqualTo(201);
        UUID id = UUID.fromString(JsonPath.read(corpo(resposta), "$.id"));
        String detalhe = corpo(como(autor, get("/api/v1/projetos/" + id)));
        assertThat(JsonPath.<String>read(detalhe, "$.titulo")).isEqualTo("Monitoramento do lago de Tucuruí");
        assertThat(JsonPath.<String>read(detalhe, "$.modalidade")).isEqualTo("PESQUISA");
        assertThat(JsonPath.<String>read(detalhe, "$.area")).isEqualTo("Computação");
        assertThat(JsonPath.<String>read(detalhe, "$.status")).isEqualTo("ABERTA");
        assertThat(JsonPath.<Integer>read(detalhe, "$.vagasRestantes")).isEqualTo(2);
        assertThat(JsonPath.<String>read(detalhe, "$.meuPapel")).isEqualTo("AUTOR");
        assertThat(JsonPath.<String>read(detalhe, "$.autor.nomeExibicao")).isEqualTo("Pessoa de teste");
        assertThat(JsonPath.<List<String>>read(detalhe, "$.competencias[*].id"))
                .containsExactlyInAnyOrderElementsOf(exigidas.stream().map(UUID::toString).toList());

        assertThat(jdbc.sql("select papel from nucleo.participante where oportunidade_id = ? and usuario_id = ?")
                .params(id, autor.id()).query(String.class).single()).isEqualTo("AUTOR");
        assertThat(eventos("PROJETO_PUBLICADO", id)).containsExactly(Map.of("ator", autor.id().toString(),
                "detalhes", "{}"));
    }

    @Test
    void dadosForaDasRegrasRecebem422ESemGravarNada() throws Exception {
        Conta autor = novoServidor();
        List<UUID> tres = competencias(3);
        var invalidos = List.of(
                projetoJson("Lago", "Descrição.", "PESQUISA", "Computação", 1, tres),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Computação", 0, tres),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Computação", 21, tres),
                projetoJson("Título válido", "   ", "PESQUISA", "Computação", 1, tres),
                projetoJson("Título válido", "x".repeat(2001), "PESQUISA", "Computação", 1, tres),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Astrologia", 1, tres),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Computação", 1, competencias(11)),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Computação", 1, List.of()),
                projetoJson("Título válido", "Descrição.", "PESQUISA", "Computação", 1, List.of(UUID.randomUUID())),
                projetoJson("Título\u0000 válido", "Descrição.", "PESQUISA", "Computação", 1, tres),
                comPrazo(projetoJson(1, tres), LocalDate.now().minusDays(2)));

        for (String invalido : invalidos) {
            var resposta = enviar(autor, post("/api/v1/projetos"), invalido);
            assertThat(resposta.getStatus()).as(invalido).isEqualTo(422);
            assertThat(resposta.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        }
        // Modalidade fora da lista nem chega a ser lida: pedido malformado.
        assertThat(enviar(autor, post("/api/v1/projetos"),
                projetoJson("Título válido", "Descrição.", "ENSINO", "Computação", 1, tres)).getStatus())
                .isEqualTo(400);
        assertThat(jdbc.sql("select count(*) from nucleo.oportunidade where autor_id = ?")
                .param(autor.id()).query(Integer.class).single()).isZero();
    }

    @Test
    void dezCompetenciasEPrazoDeHojeSaoAceitos() throws Exception {
        Conta autor = novoServidor();

        var resposta = enviar(autor, post("/api/v1/projetos"),
                comPrazo(projetoJson(1, competencias(10)), LocalDate.now(java.time.ZoneId.of("America/Belem"))));

        assertThat(resposta.getStatus()).isEqualTo(201);
    }

    // --- lista e detalhe ---

    @Test
    void listaBuscaSemAcentosFiltraPorAreaEEscondeEncerrados() throws Exception {
        Conta autor = novoServidor();
        String marca = "Marca" + ThreadLocalRandom.current().nextInt(1_000_000, 9_999_999);
        UUID antigo = publicar(autor, projetoJson("Irrigação " + marca, "Projeto antigo.", "PESQUISA",
                "Ciências agrárias", 1, competencias(2)));
        UUID novo = publicar(autor, projetoJson("Robótica " + marca, "Projeto novo, de irrigação.", "EXTENSAO",
                "Computação", 1, competencias(2)));
        UUID encerrado = publicar(autor, projetoJson("Encerrado " + marca, "Irrigação.", "PESQUISA",
                "Computação", 1, competencias(2)));
        enviar(autor, post("/api/v1/projetos/" + encerrado + "/encerramento"), "");

        String todos = corpo(como(autor, get("/api/v1/projetos").param("busca", "IRRIGACAO " + marca.toLowerCase())));
        String porDescricao = corpo(como(autor, get("/api/v1/projetos").param("busca", marca)));
        String daArea = corpo(como(autor, get("/api/v1/projetos").param("busca", marca)
                .param("area", "Ciências agrárias")));

        assertThat(JsonPath.<List<String>>read(todos, "$.itens[*].id")).containsExactly(antigo.toString());
        assertThat(JsonPath.<List<String>>read(porDescricao, "$.itens[*].id"))
                .containsExactly(novo.toString(), antigo.toString());
        assertThat(JsonPath.<List<String>>read(daArea, "$.itens[*].id")).containsExactly(antigo.toString());
        assertThat(JsonPath.<String>read(daArea, "$.itens[0].modalidade")).isEqualTo("PESQUISA");
        assertThat(JsonPath.<Integer>read(daArea, "$.itens[0].vagasRestantes")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(daArea, "$.pagina")).isZero();
    }

    @Test
    void detalheMostraCompetenciasEmComumESituacaoDaSolicitacao() throws Exception {
        Conta autor = novoServidor();
        List<UUID> taxonomia = competencias(6);
        UUID projeto = publicar(autor, projetoJson(2, taxonomia.subList(0, 4)));
        Conta aluno = comPerfil(novoAluno(), List.of(taxonomia.get(1), taxonomia.get(3), taxonomia.get(5)));

        String antes = corpo(como(aluno, get("/api/v1/projetos/" + projeto)));
        assertThat(JsonPath.<List<String>>read(antes, "$.competenciasEmComum[*].id"))
                .containsExactlyInAnyOrder(taxonomia.get(1).toString(), taxonomia.get(3).toString());
        assertThat(JsonPath.<Object>read(antes, "$.minhaSolicitacao")).isNull();
        assertThat(JsonPath.<Object>read(antes, "$.meuPapel")).isNull();
        assertThat(JsonPath.<Boolean>read(antes, "$.aceitaSolicitacoes")).isTrue();

        solicitar(aluno, projeto);
        String depois = corpo(como(aluno, get("/api/v1/projetos/" + projeto)));
        assertThat(JsonPath.<String>read(depois, "$.minhaSolicitacao.status")).isEqualTo("PENDENTE");
    }

    // --- solicitações ---

    @Test
    void solicitacaoDuplicadaPendenteRecebe409SemDuplicar() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 1);
        solicitar(aluno, projeto);

        var segunda = enviar(aluno, post("/api/v1/projetos/" + projeto + "/solicitacoes"), "{}");

        assertThat(segunda.getStatus()).isEqualTo(409);
        assertThat(solicitacoesDe(aluno)).isEqualTo(1);
    }

    @Test
    void sextaSolicitacaoPendenteRecebe422() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        for (int i = 0; i < 5; i++) {
            solicitar(aluno, publicar(autor, 1));
        }

        var sexta = enviar(aluno, post("/api/v1/projetos/" + publicar(autor, 1) + "/solicitacoes"), "{}");

        assertThat(sexta.getStatus()).isEqualTo(422);
        assertThat(JsonPath.<String>read(corpo(sexta), "$.detail"))
                .isEqualTo("Você já tem 5 solicitações pendentes. Aguarde uma resposta ou cancele uma delas.");
        assertThat(solicitacoesDe(aluno)).isEqualTo(5);
    }

    @Test
    void projetoEncerradoOuComPrazoVencidoNaoAceitaSolicitacao() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID encerrado = publicar(autor, 1);
        enviar(autor, post("/api/v1/projetos/" + encerrado + "/encerramento"), "");
        UUID vencido = publicar(autor, 1);
        jdbc.sql("update nucleo.oportunidade set inscricoes_ate = current_date - 2 where id = ?")
                .param(vencido).update();

        assertThat(enviar(aluno, post("/api/v1/projetos/" + encerrado + "/solicitacoes"), "{}").getStatus())
                .isEqualTo(422);
        assertThat(enviar(aluno, post("/api/v1/projetos/" + vencido + "/solicitacoes"), "{}").getStatus())
                .isEqualTo(422);
        assertThat(solicitacoesDe(aluno)).isZero();
    }

    @Test
    void participanteNaoSolicitaDeNovo() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 2);
        aceitar(autor, solicitar(aluno, projeto));

        var resposta = enviar(aluno, post("/api/v1/projetos/" + projeto + "/solicitacoes"), "{}");

        assertThat(resposta.getStatus()).isEqualTo(422);
        assertThat(JsonPath.<String>read(corpo(resposta), "$.detail")).isEqualTo("Você já faz parte desta equipe.");
    }

    @Test
    void alunoSemPerfilSolicitaNormalmenteComMensagem() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 1);

        var resposta = enviar(aluno, post("/api/v1/projetos/" + projeto + "/solicitacoes"),
                "{\"mensagem\":\"  Tenho interesse <b>real</b>.  \"}");

        assertThat(resposta.getStatus()).isEqualTo(201);
        assertThat(JsonPath.<String>read(corpo(resposta), "$.mensagem")).isEqualTo("Tenho interesse <b>real</b>.");
        assertThat(enviar(aluno, post("/api/v1/projetos/" + publicar(autor, 1) + "/solicitacoes"),
                "{\"mensagem\":\"" + "a".repeat(501) + "\"}").getStatus()).isEqualTo(422);
    }

    @Test
    void cancelarLiberaNovaSolicitacaoEMinhasSolicitacoesMostraASituacao() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 1);
        UUID primeira = solicitar(aluno, projeto);

        assertThat(enviar(aluno, delete("/api/v1/solicitacoes/" + primeira), "").getStatus()).isEqualTo(204);
        assertThat(enviar(aluno, delete("/api/v1/solicitacoes/" + primeira), "").getStatus()).isEqualTo(409);
        UUID segunda = solicitar(aluno, projeto);

        String minhas = corpo(como(aluno, get("/api/v1/me/solicitacoes")));
        assertThat(JsonPath.<List<String>>read(minhas, "$[*].id"))
                .containsExactly(segunda.toString(), primeira.toString());
        assertThat(JsonPath.<List<String>>read(minhas, "$[*].status")).containsExactly("PENDENTE", "CANCELADA");
        assertThat(JsonPath.<String>read(minhas, "$[0].oportunidade.titulo"))
                .isEqualTo("Monitoramento do lago de Tucuruí");
    }

    // --- aceite, recusa e vagas ---

    @Test
    void aceiteCriaMembroERegistraAuditoria() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 2);
        UUID solicitacao = solicitar(aluno, projeto);

        assertThat(aceitar(autor, solicitacao).getStatus()).isEqualTo(204);

        assertThat(statusDaSolicitacao(solicitacao)).isEqualTo("ACEITA");
        assertThat(jdbc.sql("select papel from nucleo.participante where oportunidade_id = ? and usuario_id = ?")
                .params(projeto, aluno.id()).query(String.class).single()).isEqualTo("MEMBRO");
        assertThat(eventos("SOLICITACAO_ACEITA", solicitacao)).containsExactly(Map.of("ator",
                autor.id().toString(), "detalhes", "{}"));
        assertThat(JsonPath.<Integer>read(corpo(como(aluno, get("/api/v1/projetos/" + projeto))),
                "$.vagasRestantes")).isEqualTo(1);

        // Já respondida: aceitar ou recusar de novo é conflito.
        assertThat(aceitar(autor, solicitacao).getStatus()).isEqualTo(409);
        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + solicitacao + "/recusa"), "").getStatus())
                .isEqualTo(409);
    }

    @Test
    void recusaRegistraAuditoriaSemTextoLivre() throws Exception {
        Conta autor = novoServidor();
        Conta aluno = novoAluno();
        UUID projeto = publicar(autor, 1);
        UUID solicitacao = enviarSolicitacao(aluno, projeto, "Mensagem que não vai para a auditoria");

        assertThat(enviar(autor, post("/api/v1/solicitacoes/" + solicitacao + "/recusa"), "").getStatus())
                .isEqualTo(204);

        assertThat(eventos("SOLICITACAO_RECUSADA", solicitacao)).containsExactly(Map.of("ator",
                autor.id().toString(), "detalhes", "{}"));
        assertThat(jdbc.sql("select count(*) from auditoria.evento_auditoria e where position(? in e::text) > 0")
                .param("Mensagem que não vai").query(Integer.class).single()).isZero();
    }

    @Test
    void semVagaOAceiteRecebe409EASolicitacaoContinuaPendente() throws Exception {
        Conta autor = novoServidor();
        UUID projeto = publicar(autor, 1);
        UUID primeira = solicitar(novoAluno(), projeto);
        UUID segunda = solicitar(novoAluno(), projeto);
        assertThat(aceitar(autor, primeira).getStatus()).isEqualTo(204);

        var semVaga = aceitar(autor, segunda);

        assertThat(semVaga.getStatus()).isEqualTo(409);
        assertThat(JsonPath.<String>read(corpo(semVaga), "$.detail"))
                .isEqualTo("Não há vagas restantes. A solicitação continua pendente.");
        assertThat(statusDaSolicitacao(segunda)).isEqualTo("PENDENTE");
        assertThat(membros(projeto)).isEqualTo(1);
    }

    /**
     * Dois aceites ao mesmo tempo para a última vaga. O primeiro aceite fica com a transação
     * aberta (já criou o membro, ainda sem commit) enquanto o segundo é pedido. Com o
     * bloqueio da oportunidade, o segundo espera, vê a vaga ocupada e recebe 409. Sem o
     * bloqueio, o segundo não enxerga o membro ainda não gravado e também aceitaria: dois
     * membros para uma vaga, e este teste falha.
     */
    @Test
    void doisAceitesSimultaneosParaAUltimaVaga() throws Exception {
        Conta autor = novoServidor();
        UUID projeto = publicar(autor, 1);
        UUID primeira = solicitar(novoAluno(), projeto);
        UUID segunda = solicitar(novoAluno(), projeto);
        var primeiroEmAndamento = new CountDownLatch(1);
        var liberarPrimeiro = new CountDownLatch(1);

        CompletableFuture<Void> primeiro = CompletableFuture.runAsync(() ->
                new TransactionTemplate(transacoes).executeWithoutResult(transacao -> {
                    manterSolicitacoes.aceitar(primeira, autor.id());
                    primeiroEmAndamento.countDown();
                    aguardar(liberarPrimeiro);
                }));
        aguardar(primeiroEmAndamento);
        CompletableFuture<Integer> segundo = CompletableFuture.supplyAsync(() -> {
            try {
                return aceitar(autor, segunda).getStatus();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        // Com o bloqueio, o segundo aceite fica esperando o primeiro terminar.
        boolean segundoTerminouAntes;
        try {
            segundo.get(1500, TimeUnit.MILLISECONDS);
            segundoTerminouAntes = true;
        } catch (TimeoutException e) {
            segundoTerminouAntes = false;
        }
        liberarPrimeiro.countDown();
        primeiro.get(10, TimeUnit.SECONDS);

        assertThat(segundo.get(10, TimeUnit.SECONDS)).isEqualTo(409);
        assertThat(segundoTerminouAntes).isFalse();
        assertThat(membros(projeto)).isEqualTo(1);
        assertThat(statusDaSolicitacao(primeira)).isEqualTo("ACEITA");
        assertThat(statusDaSolicitacao(segunda)).isEqualTo("PENDENTE");
    }

    // --- o que cada um enxerga ---

    @Test
    void equipeMostraOsEmailsSoParaQuemParticipa() throws Exception {
        Conta autor = comPerfil(novoServidor(), List.of());
        Conta membro = comPerfil(novoAluno(), List.of());
        Conta estranho = novoAluno();
        UUID projeto = publicar(autor, 2);
        aceitar(autor, solicitar(membro, projeto));

        String vistaPeloMembro = corpo(como(membro, get("/api/v1/projetos/" + projeto + "/equipe")));

        assertThat(JsonPath.<List<String>>read(vistaPeloMembro, "$[*].papel")).containsExactly("AUTOR", "MEMBRO");
        assertThat(JsonPath.<List<String>>read(vistaPeloMembro, "$[*].email"))
                .containsExactly(autor.email(), membro.email());
        assertThat(JsonPath.<String>read(vistaPeloMembro, "$[0].nomeExibicao")).isEqualTo("Pessoa de teste");
        assertThat(JsonPath.<String>read(corpo(como(membro, get("/api/v1/projetos/" + projeto))), "$.meuPapel"))
                .isEqualTo("MEMBRO");

        var vistaPeloEstranho = como(estranho, get("/api/v1/projetos/" + projeto + "/equipe"));
        assertThat(vistaPeloEstranho.getStatus()).isEqualTo(404);
        assertThat(corpo(vistaPeloEstranho)).doesNotContain("@");
    }

    @Test
    void solicitacoesVistasPeloAutorNaoTemMatriculaNemEmail() throws Exception {
        Conta autor = novoServidor();
        List<UUID> taxonomia = competencias(2);
        Conta aluno = comPerfil(novoAluno(), taxonomia);
        UUID projeto = publicar(autor, 1);
        solicitar(aluno, projeto);

        String recebidas = corpo(como(autor, get("/api/v1/projetos/" + projeto + "/solicitacoes")));

        assertThat(JsonPath.<String>read(recebidas, "$[0].solicitante.nomeExibicao")).isEqualTo("Pessoa de teste");
        assertThat(JsonPath.<String>read(recebidas, "$[0].solicitante.curso"))
                .isEqualTo("Bacharelado em Ciência da Computação");
        assertThat(JsonPath.<List<String>>read(recebidas, "$[0].solicitante.competencias[*].id"))
                .containsExactlyInAnyOrderElementsOf(taxonomia.stream().map(UUID::toString).toList());
        assertThat(recebidas).doesNotContain(aluno.matricula()).doesNotContain(aluno.email()).doesNotContain("@");
    }

    @Test
    void meusProjetosContaAsPendentes() throws Exception {
        Conta autor = novoServidor();
        UUID projeto = publicar(autor, 3);
        solicitar(novoAluno(), projeto);
        aceitar(autor, solicitar(novoAluno(), projeto));
        solicitar(novoAluno(), projeto);

        String meus = corpo(como(autor, get("/api/v1/me/projetos")));

        assertThat(JsonPath.<List<String>>read(meus, "$[*].id")).containsExactly(projeto.toString());
        assertThat(JsonPath.<Integer>read(meus, "$[0].pendentes")).isEqualTo(2);
        assertThat(JsonPath.<Integer>read(meus, "$[0].vagasRestantes")).isEqualTo(2);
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

    private Conta comPerfil(Conta conta, List<UUID> competencias) throws Exception {
        String curso = conta.matricula() == null ? "" : ",\"cursoId\":\"" + jdbc.sql(
                "select id from nucleo.curso where nome = 'Bacharelado em Ciência da Computação'")
                .query(UUID.class).single() + "\"";
        assertThat(enviar(conta, put("/api/v1/me/perfil"), "{\"nomeExibicao\":\"Pessoa de teste\"" + curso + "}")
                .getStatus()).isEqualTo(200);
        assertThat(enviar(conta, put("/api/v1/me/competencias"), "{\"competencias\":" + lista(competencias) + "}")
                .getStatus()).isEqualTo(200);
        return conta;
    }

    private List<UUID> competencias(int quantidade) {
        return jdbc.sql("select id from nucleo.competencia order by nome limit ?")
                .param(quantidade).query(UUID.class).list();
    }

    private UUID publicar(Conta autor, int vagas) throws Exception {
        return publicar(autor, projetoJson(vagas, competencias(3)));
    }

    private UUID publicar(Conta autor, String json) throws Exception {
        var resposta = enviar(autor, post("/api/v1/projetos"), json);
        assertThat(resposta.getStatus()).as(corpo(resposta)).isEqualTo(201);
        return UUID.fromString(JsonPath.read(corpo(resposta), "$.id"));
    }

    private UUID solicitar(Conta aluno, UUID projeto) throws Exception {
        return enviarSolicitacao(aluno, projeto, null);
    }

    private UUID enviarSolicitacao(Conta aluno, UUID projeto, String mensagem) throws Exception {
        String corpo = mensagem == null ? "{}" : "{\"mensagem\":\"" + mensagem + "\"}";
        var resposta = enviar(aluno, post("/api/v1/projetos/" + projeto + "/solicitacoes"), corpo);
        assertThat(resposta.getStatus()).as(corpo(resposta)).isEqualTo(201);
        return UUID.fromString(JsonPath.read(corpo(resposta), "$.id"));
    }

    private MockHttpServletResponse aceitar(Conta autor, UUID solicitacao) throws Exception {
        return enviar(autor, post("/api/v1/solicitacoes/" + solicitacao + "/aceite"), "");
    }

    private static String projetoJson(int vagas, List<UUID> competencias) {
        return projetoJson("Monitoramento do lago de Tucuruí", "Coleta e análise de dados da água.", "PESQUISA",
                "Computação", vagas, competencias);
    }

    private static String projetoJson(String titulo, String descricao, String modalidade, String area, int vagas,
                                      List<UUID> competencias) {
        return """
                {"titulo":"%s","descricao":"%s","modalidade":"%s","area":"%s","orientadorNome":"Prof. Lima",\
                "vagas":%d,"competencias":%s}"""
                .formatted(titulo.replace("\u0000", "\\u0000"), descricao, modalidade, area, vagas,
                        lista(competencias));
    }

    private static String comPrazo(String json, LocalDate prazo) {
        return json.substring(0, json.length() - 1) + ",\"inscricoesAte\":\"" + prazo + "\"}";
    }

    private static String lista(List<UUID> ids) {
        return ids.stream().map(id -> "\"" + id + "\"").collect(Collectors.joining(",", "[", "]"));
    }

    private String statusDoProjeto(UUID projeto) {
        return jdbc.sql("select status from nucleo.oportunidade where id = ?").param(projeto)
                .query(String.class).single();
    }

    private String statusDaSolicitacao(UUID solicitacao) {
        return jdbc.sql("select status from nucleo.solicitacao where id = ?").param(solicitacao)
                .query(String.class).single();
    }

    private int solicitacoesDe(Conta aluno) {
        return jdbc.sql("select count(*) from nucleo.solicitacao where solicitante_id = ?").param(aluno.id())
                .query(Integer.class).single();
    }

    private int membros(UUID projeto) {
        return jdbc.sql("select count(*) from nucleo.participante where oportunidade_id = ? and papel = 'MEMBRO'")
                .param(projeto).query(Integer.class).single();
    }

    private List<Map<String, String>> eventos(String acao, UUID alvo) {
        return jdbc.sql("""
                        select ator_id::text as ator, coalesce(detalhes::text, '{}') as detalhes
                          from auditoria.evento_auditoria where acao = ? and alvo_id = ?
                        """)
                .params(acao, alvo)
                .query((linha, n) -> Map.of("ator", linha.getString("ator"), "detalhes", linha.getString("detalhes")))
                .list();
    }

    private int status(Conta conta, MockHttpServletRequestBuilder requisicao) throws Exception {
        return como(conta, requisicao).getStatus();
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

    private static void aguardar(CountDownLatch sinal) {
        try {
            if (!sinal.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Tempo esgotado");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
