package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.RelogioAjustavel;
import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.ConferirSenha;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LoginSessaoTest {

    private static final String SENHA = "cavalo correto bateria grampo";
    private static final String INCORRETOS = "Matrícula, e-mail ou senha incorretos.";

    @TestConfiguration(proxyBeanMethods = false)
    static class Relogio {

        @Bean
        @Primary
        RelogioAjustavel relogioAjustavel() {
            return new RelogioAjustavel();
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RelogioAjustavel relogio;

    @Autowired
    ApplicationContext contexto;

    @Autowired
    ConferirSenha conferirSenha;

    @MockitoSpyBean
    PasswordEncoder encoder;

    @MockitoSpyBean
    UserDetailsService usuariosParaLogin;

    // Próprio de cada teste: limite por IP e eventos de auditoria não se misturam.
    private final String ip = novoIp();

    @AfterEach
    void reiniciarRelogio() {
        relogio.reiniciar();
    }

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
        ConferenciaDaAuditoria.naoContem(jdbc, SENHA);
    }

    // --- login ---

    @Test
    void alunoEntraComAMatricula() throws Exception {
        Conta aluno = novoAluno();

        MockHttpServletResponse resposta = login(aluno.matricula(), SENHA);

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(sessaoDe(resposta)).isNotNull();
        assertThat(json(resposta)).containsOnly(
                Map.entry("id", aluno.id().toString()),
                Map.entry("tipoConta", "ALUNO"),
                Map.entry("papeis", List.of()),
                Map.entry("matricula", aluno.matricula()),
                Map.entry("perfilCompleto", false));
    }

    @Test
    void alunoEntraComOEmailInstitucionalEmQualquerCaixa() throws Exception {
        Conta aluno = novoAluno();

        assertThat(login("  " + aluno.email().toUpperCase() + " ", SENHA).getStatus()).isEqualTo(200);
    }

    @Test
    void servidorEntraComOEmail() throws Exception {
        Conta servidor = novoServidor("ADMIN");

        MockHttpServletResponse resposta = login(servidor.email(), SENHA);

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(json(resposta)).containsOnly(
                Map.entry("id", servidor.id().toString()),
                Map.entry("tipoConta", "SERVIDOR"),
                Map.entry("papeis", List.of("SERVIDOR", "ADMIN")),
                Map.entry("email", servidor.email()),
                Map.entry("perfilCompleto", false));
    }

    @Test
    void loginAtualizaOUltimoAcessoSemMexerNaVersao() throws Exception {
        Conta aluno = novoAluno();

        login(aluno.matricula(), SENHA);

        Map<String, Object> linha = jdbc.sql("select ultimo_acesso_em, versao from identidade.usuario where id = ?")
                .param(aluno.id())
                .query().singleRow();
        assertThat(((Timestamp) linha.get("ultimo_acesso_em")).toInstant())
                .isCloseTo(Instant.now(), within(Duration.ofMinutes(1)));
        assertThat(linha.get("versao")).isEqualTo(0L);
    }

    @Test
    void papelRevogadoNaoAparece() throws Exception {
        Conta servidor = novoServidor("ADMIN");
        jdbc.sql("update identidade.papel_usuario set revogado_em = now() where usuario_id = ? and papel = 'ADMIN'")
                .param(servidor.id()).update();

        assertThat(json(login(servidor.email(), SENHA))).containsEntry("papeis", List.of("SERVIDOR"));
    }

    @Test
    void qualquerFalhaTemAMesmaResposta() throws Exception {
        Conta ativa = novoAluno();
        Conta suspensa = novoAluno();
        mudarStatus(suspensa, "SUSPENSA");
        Conta pendente = novoAluno();
        mudarStatus(pendente, "PENDENTE");
        Conta excluida = novoAluno();
        mudarStatus(excluida, "EXCLUIDA");

        List<MockHttpServletResponse> respostas = List.of(
                login(ativa.matricula(), "senha errada qualquer"),
                login(novaMatricula(), SENHA),
                login(novoEmail(), SENHA),
                login(suspensa.matricula(), SENHA),
                login(pendente.matricula(), SENHA),
                login(excluida.matricula(), SENHA),
                login("nem-matricula-nem-email", SENHA),
                login("com\\u0000nulo@ifpa.edu.br", SENHA),
                login(ativa.matricula(), ""),
                login(ativa.matricula(), "x".repeat(5000)),
                enviarLogin("{}"));

        MockHttpServletResponse primeira = respostas.getFirst();
        assertThat(primeira.getStatus()).isEqualTo(401);
        assertThat(primeira.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat((String) JsonPath.read(corpo(primeira), "$.detail")).isEqualTo(INCORRETOS);
        assertThat(respostas).allSatisfy(resposta -> {
            assertThat(resposta.getStatus()).isEqualTo(401);
            assertThat(corpo(resposta)).isEqualTo(corpo(primeira));
            assertThat(resposta.getContentType()).isEqualTo(primeira.getContentType());
            assertThat(resposta.getHeaderNames()).containsExactlyInAnyOrderElementsOf(primeira.getHeaderNames());
            assertThat(sessaoDe(resposta)).isNull();
        });
    }

    // RNF-SEG-21: o custo do Argon2 é pago exatamente uma vez em todos os casos.
    @Test
    void hashEhCalculadoUmaVezExistaOuNaoAConta() throws Exception {
        Conta ativa = novoAluno();
        Conta suspensa = novoAluno();
        mudarStatus(suspensa, "SUSPENSA");
        login(novaMatricula(), SENHA);   // prepara o hash fictício do provedor

        for (String identificador : List.of(ativa.matricula(), novaMatricula(), novoEmail(),
                suspensa.matricula(), "formato-invalido")) {
            clearInvocations(encoder);
            assertThat(login(identificador, "senha errada qualquer").getStatus()).isEqualTo(401);
            verify(encoder, times(1)).matches(eq("senha errada qualquer"), anyString());
            verify(encoder, never()).encode(any());
        }
    }

    @Test
    void falhaInternaNaoSaiComoCredencialIncorreta() {
        doThrow(new IllegalArgumentException("banco fora do ar")).when(usuariosParaLogin).loadUserByUsername(any());
        try {
            assertThatThrownBy(() -> conferirSenha.executar(novaMatricula(), SENHA, ip))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Falha ao conferir a senha");
        } finally {
            reset(usuariosParaLogin);
        }
    }

    @Test
    void semTokenCsrfEhRecusado() throws Exception {
        Conta aluno = novoAluno();

        var resposta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDoLogin(aluno.matricula(), SENHA)))
                .andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(403);
        assertThat(resposta.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(sessaoDe(resposta)).isNull();
    }

    // --- sessão e cookie ---

    @Test
    void identificadorDaSessaoMudaNoLoginEOAnteriorDeixaDeValer() throws Exception {
        Conta primeira = novoAluno();
        Conta segunda = novoAluno();
        Cookie antes = sessaoDe(login(primeira.matricula(), SENHA));

        MockHttpServletResponse resposta = mvc.perform(comCsrf(comIp(post("/api/v1/auth/login")))
                        .cookie(antes)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDoLogin(segunda.matricula(), SENHA)))
                .andReturn().getResponse();
        Cookie depois = sessaoDe(resposta);

        assertThat(depois.getValue()).isNotEqualTo(antes.getValue());
        assertThat(me(antes).getStatus()).isEqualTo(401);
        assertThat(json(me(depois))).containsEntry("id", segunda.id().toString());
        assertThat(sessoesNoBanco(primeira)).isZero();
    }

    @Test
    void identificadorDeSessaoEscolhidoPorOutroNaoEhAdotado() throws Exception {
        Conta aluno = novoAluno();
        String plantado = Base64.getEncoder().encodeToString(UUID.randomUUID().toString().getBytes());

        Cookie emitido = sessaoDe(mvc.perform(comCsrf(comIp(post("/api/v1/auth/login")))
                        .cookie(new Cookie("SESSION", plantado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDoLogin(aluno.matricula(), SENHA)))
                .andReturn().getResponse());

        assertThat(emitido.getValue()).isNotEqualTo(plantado);
    }

    @Test
    void tokenCsrfMudaNoLogin() throws Exception {
        Conta aluno = novoAluno();
        String antes = UUID.randomUUID().toString();

        MockHttpServletResponse resposta = mvc.perform(comIp(post("/api/v1/auth/login"))
                        .cookie(new Cookie("XSRF-TOKEN", antes))
                        .header("X-XSRF-TOKEN", antes)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDoLogin(aluno.matricula(), SENHA)))
                .andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(200);
        assertThat(resposta.getCookie("XSRF-TOKEN").getValue()).isNotBlank().isNotEqualTo(antes);
    }

    @Test
    void sessaoPertenceAoIdDoUsuarioENaoGuardaOutrosDados() throws Exception {
        Conta aluno = novoAluno();

        login(aluno.matricula(), SENHA);

        assertThat(sessoesNoBanco(aluno)).isEqualTo(1);
        Integer comDados = jdbc.sql("""
                        select count(*) from spring_session s
                          join spring_session_attributes a on a.session_primary_id = s.primary_id
                         where s.principal_name = ?
                           and (position(convert_to(?, 'UTF8') in a.attribute_bytes) > 0
                             or position(convert_to('$argon2', 'UTF8') in a.attribute_bytes) > 0
                             or position(convert_to(?, 'UTF8') in a.attribute_bytes) > 0)
                        """)
                .params(aluno.id().toString(), aluno.matricula(), SENHA)
                .query(Integer.class).single();
        assertThat(comDados).isZero();
    }

    @Test
    void inatividadeEhMenorParaPapelElevado() throws Exception {
        Conta aluno = novoAluno();
        Conta servidor = novoServidor();
        Conta admin = novoServidor("ADMIN");
        Conta coordenacao = novoServidor("COORDENACAO");

        for (Conta conta : List.of(aluno, servidor, admin, coordenacao)) {
            assertThat(login(conta.email(), SENHA).getStatus()).isEqualTo(200);
        }

        assertThat(inatividade(aluno)).isEqualTo(60 * 60);
        assertThat(inatividade(servidor)).isEqualTo(60 * 60);
        assertThat(inatividade(admin)).isEqualTo(15 * 60);
        assertThat(inatividade(coordenacao)).isEqualTo(15 * 60);
    }

    @Test
    void sessaoInativaDeixaDeValer() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));
        // O Spring Session usa o relógio do sistema: recua o último acesso em 61 minutos.
        jdbc.sql("""
                        update spring_session set last_access_time = last_access_time - 61 * 60 * 1000,
                                                  expiry_time = expiry_time - 61 * 60 * 1000
                         where principal_name = ?
                        """)
                .param(aluno.id().toString()).update();

        assertThat(me(sessao).getStatus()).isEqualTo(401);
    }

    @Test
    void sessaoComMaisDeDozeHorasEhInvalidadaMesmoComAtividade() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));

        for (int hora = 1; hora < 12; hora++) {
            relogio.avancar(Duration.ofHours(1));
            assertThat(me(sessao).getStatus()).as("após %d h", hora).isEqualTo(200);
        }
        relogio.avancar(Duration.ofHours(1));

        assertThat(me(sessao).getStatus()).isEqualTo(401);
        assertThat(sessoesNoBanco(aluno)).isZero();
    }

    @Test
    void recusaDeAnonimoNaoAbreSessaoNoBanco() throws Exception {
        int antes = jdbc.sql("select count(*) from spring_session").query(Integer.class).single();

        MockHttpServletResponse resposta = mvc.perform(get("/api/v1/me")).andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(401);
        assertThat(sessaoDe(resposta)).isNull();
        assertThat(jdbc.sql("select count(*) from spring_session").query(Integer.class).single()).isEqualTo(antes);
    }

    // --- limite de tentativas ---

    @Test
    void sextaFalhaParaOMesmoIdentificadorResponde429SemCalcularOHash() throws Exception {
        Conta aluno = novoAluno();
        falhar(aluno.matricula(), 5);
        clearInvocations(encoder);

        MockHttpServletResponse sexta = login(aluno.matricula(), SENHA);

        assertThat(sexta.getStatus()).isEqualTo(429);
        assertThat(Long.parseLong(sexta.getHeader("Retry-After"))).isBetween(1L, 60L);
        verify(encoder, never()).matches(any(), any());
    }

    @Test
    void identificadorInexistenteTemOMesmoBloqueioDoExistente() throws Exception {
        Conta aluno = novoAluno();
        String inexistente = novaMatricula();
        falhar(aluno.matricula(), 5);
        falhar(inexistente, 5);

        MockHttpServletResponse existente429 = login(aluno.matricula(), SENHA);
        MockHttpServletResponse inexistente429 = login(inexistente, SENHA);

        assertThat(inexistente429.getStatus()).isEqualTo(existente429.getStatus()).isEqualTo(429);
        assertThat(corpo(inexistente429)).isEqualTo(corpo(existente429));
        assertThat(inexistente429.getHeader("Retry-After")).isNotBlank();
    }

    @Test
    void matriculaEEmailDoMesmoAlunoContamJuntos() throws Exception {
        Conta aluno = novoAluno();
        falhar(aluno.matricula(), 3);
        falhar(aluno.email(), 2);

        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(429);
        assertThat(login(aluno.email(), SENHA).getStatus()).isEqualTo(429);
    }

    @Test
    void depoisDoTempoDeEsperaOLoginVoltaAFuncionar() throws Exception {
        Conta aluno = novoAluno();
        falhar(aluno.matricula(), 5);
        long espera = Long.parseLong(login(aluno.matricula(), SENHA).getHeader("Retry-After"));

        relogio.avancar(Duration.ofSeconds(espera));

        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(200);
    }

    @Test
    void vigesimaPrimeiraFalhaDoMesmoIpResponde429() throws Exception {
        for (int i = 0; i < 20; i++) {
            assertThat(login(novaMatricula(), SENHA).getStatus()).isEqualTo(401);
        }

        MockHttpServletResponse resposta = login(novoAluno().matricula(), SENHA);

        assertThat(resposta.getStatus()).isEqualTo(429);
        assertThat(Long.parseLong(resposta.getHeader("Retry-After"))).isBetween(1L, 15 * 60L);
    }

    @Test
    void tentativasSimultaneasNaoPassamDoLimite() throws Exception {
        Conta aluno = novoAluno();
        var tentativas = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 12; i++) {
            tentativas.add(() -> login(aluno.matricula(), "senha errada qualquer").getStatus());
        }
        var executor = Executors.newFixedThreadPool(12);
        try {
            var status = new ArrayList<Integer>();
            for (Future<Integer> futuro : executor.invokeAll(tentativas)) {
                status.add(futuro.get());
            }
            assertThat(status).filteredOn(s -> s == 401).hasSize(5);
            assertThat(status).filteredOn(s -> s == 429).hasSize(7);
        } finally {
            executor.shutdownNow();
        }
    }

    // --- /me, logout e encerramento ---

    @Test
    void meSemSessaoResponde401EmJson() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(get("/api/v1/me")).andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(401);
        assertThat(resposta.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(resposta.getHeader("Location")).isNull();
        assertThat(resposta.getHeader("WWW-Authenticate")).isNull();
    }

    @Test
    void meComSessaoDevolveOsDadosESoEles() throws Exception {
        Conta aluno = novoAluno();
        Conta servidor = novoServidor();

        assertThat(json(me(sessaoDe(login(aluno.matricula(), SENHA)))).keySet())
                .containsExactlyInAnyOrder("id", "tipoConta", "papeis", "matricula", "perfilCompleto");
        assertThat(json(me(sessaoDe(login(servidor.email(), SENHA))))).containsOnly(
                Map.entry("id", servidor.id().toString()),
                Map.entry("tipoConta", "SERVIDOR"),
                Map.entry("papeis", List.of("SERVIDOR")),
                Map.entry("email", servidor.email()),
                Map.entry("perfilCompleto", false));
    }

    @Test
    void contaSuspensaComSessaoAbertaResponde401() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));
        mudarStatus(aluno, "SUSPENSA");

        assertThat(me(sessao).getStatus()).isEqualTo(401);
    }

    @Test
    void logoutInvalidaASessao() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));
        assertThat(me(sessao).getStatus()).isEqualTo(200);

        assertThat(enviarCom(sessao, "/api/v1/auth/logout").getStatus()).isEqualTo(204);

        assertThat(me(sessao).getStatus()).isEqualTo(401);
        assertThat(sessoesNoBanco(aluno)).isZero();
    }

    @Test
    void logoutMantemAsOutrasSessoes() throws Exception {
        Conta aluno = novoAluno();
        Cookie primeira = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie segunda = sessaoDe(login(aluno.matricula(), SENHA));

        enviarCom(primeira, "/api/v1/auth/logout");

        assertThat(me(segunda).getStatus()).isEqualTo(200);
    }

    @Test
    void encerramentoInvalidaTodasAsSessoesDoUsuarioESoDele() throws Exception {
        Conta aluno = novoAluno();
        Cookie primeira = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie segunda = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie deOutro = sessaoDe(login(novoAluno().matricula(), SENHA));

        assertThat(enviarCom(primeira, "/api/v1/auth/sessoes/encerramento").getStatus()).isEqualTo(204);

        assertThat(me(primeira).getStatus()).isEqualTo(401);
        assertThat(me(segunda).getStatus()).isEqualTo(401);
        assertThat(me(deOutro).getStatus()).isEqualTo(200);
        assertThat(sessoesNoBanco(aluno)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/auth/logout", "/api/v1/auth/sessoes/encerramento"})
    void saidaExigeSessaoECsrf(String rota) throws Exception {
        Cookie sessao = sessaoDe(login(novoAluno().matricula(), SENHA));

        assertThat(mvc.perform(comCsrf(post(rota))).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post(rota).cookie(sessao)).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(me(sessao).getStatus()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/login", "/logout"})
    void paginasPadraoDoSpringSecurityNaoExistem(String rota) throws Exception {
        MockHttpServletResponse resposta = mvc.perform(comCsrf(post(rota))).andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(401);
        assertThat(resposta.getHeader("Location")).isNull();
    }

    @Test
    void naoExisteUsuarioPadraoEmMemoria() {
        assertThat(contexto.getBeansOfType(InMemoryUserDetailsManager.class)).isEmpty();
        assertThat(contexto.getBeansOfType(UserDetailsService.class)).hasSize(1);
    }

    // --- auditoria ---

    @Test
    void loginEFalhasSaoAuditadosSemOIdentificador() throws Exception {
        Conta aluno = novoAluno();
        falhar(aluno.matricula(), 1);
        login(aluno.matricula(), SENHA);
        String bloqueado = novaMatricula();
        falhar(bloqueado, 5);
        login(bloqueado, SENHA);

        List<Map<String, Object>> eventos = jdbc.sql("""
                        select acao, resultado, ator_id, alvo_id, detalhes ->> 'motivo' as motivo
                          from auditoria.evento_auditoria where origem_ip = ? order by ocorrido_em
                        """)
                .param(ip)
                .query().listOfRows();
        assertThat(eventos).hasSize(8);
        assertThat(eventos.get(0)).containsEntry("acao", "LOGIN_FALHA").containsEntry("resultado", "FALHA")
                .containsEntry("ator_id", null).containsEntry("alvo_id", null).containsEntry("motivo", "CREDENCIAL");
        assertThat(eventos.get(1)).containsEntry("acao", "LOGIN_SUCESSO").containsEntry("resultado", "SUCESSO")
                .containsEntry("ator_id", aluno.id()).containsEntry("alvo_id", aluno.id());
        assertThat(eventos.getLast()).containsEntry("acao", "LOGIN_FALHA").containsEntry("motivo", "BLOQUEIO");
        ConferenciaDaAuditoria.naoContem(jdbc, aluno.matricula(), bloqueado);
    }

    @Test
    void saidasSaoAuditadas() throws Exception {
        Conta aluno = novoAluno();
        enviarCom(sessaoDe(login(aluno.matricula(), SENHA)), "/api/v1/auth/logout");
        enviarCom(sessaoDe(login(aluno.matricula(), SENHA)), "/api/v1/auth/sessoes/encerramento");

        assertThat(jdbc.sql("select acao from auditoria.evento_auditoria where ator_id = ? order by ocorrido_em")
                .param(aluno.id())
                .query(String.class).list())
                .containsExactly("LOGIN_SUCESSO", "LOGOUT", "LOGIN_SUCESSO", "SESSOES_ENCERRADAS");
    }

    // --- apoio ---

    private record Conta(UUID id, String matricula, String email) {
    }

    private Conta novoAluno() {
        String matricula = novaMatricula();
        return inserir("ALUNO", matricula, matricula + "@aluno.ifpa.edu.br");
    }

    private Conta novoServidor(String... papeisElevados) {
        Conta servidor = inserir("SERVIDOR", null, novoEmail());
        conceder(servidor, "SERVIDOR");
        for (String papel : papeisElevados) {
            conceder(servidor, papel);
        }
        return servidor;
    }

    private Conta inserir(String tipo, String matricula, String email) {
        UUID id = jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, matricula, email, senha_hash, status)
                        values (?, ?, ?, ?, 'ATIVA') returning id
                        """)
                .params(tipo, matricula, email, encoder.encode(SENHA))
                .query(UUID.class).single();
        return new Conta(id, matricula, email);
    }

    private void conceder(Conta conta, String papel) {
        jdbc.sql("insert into identidade.papel_usuario (usuario_id, papel, curso_id) values (?, ?, ?)")
                .params(conta.id(), papel, "COORDENACAO".equals(papel) ? UUID.randomUUID() : null)
                .update();
    }

    private void mudarStatus(Conta conta, String status) {
        jdbc.sql("update identidade.usuario set status = ? where id = ?").params(status, conta.id()).update();
    }

    private void falhar(String identificador, int vezes) throws Exception {
        for (int i = 0; i < vezes; i++) {
            assertThat(login(identificador, "senha errada qualquer").getStatus()).isEqualTo(401);
        }
    }

    private MockHttpServletResponse login(String identificador, String senha) throws Exception {
        return enviarLogin(corpoDoLogin(identificador, senha));
    }

    private MockHttpServletResponse enviarLogin(String corpo) throws Exception {
        return mvc.perform(comCsrf(comIp(post("/api/v1/auth/login")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse me(Cookie sessao) throws Exception {
        return mvc.perform(get("/api/v1/me").cookie(sessao)).andReturn().getResponse();
    }

    private MockHttpServletResponse enviarCom(Cookie sessao, String rota) throws Exception {
        return mvc.perform(comCsrf(comIp(post(rota))).cookie(sessao)).andReturn().getResponse();
    }

    private MockHttpServletRequestBuilder comIp(MockHttpServletRequestBuilder requisicao) {
        return requisicao.with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
    }

    // Cookie e cabeçalho, como o frontend faz. O csrf() do spring-security-test trocaria o
    // repositório da cadeia por um em sessão, e os testes deixariam de ver o comportamento real.
    private static MockHttpServletRequestBuilder comCsrf(MockHttpServletRequestBuilder requisicao) {
        String token = UUID.randomUUID().toString();
        return requisicao.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
    }

    private int sessoesNoBanco(Conta conta) {
        return jdbc.sql("select count(*) from spring_session where principal_name = ?")
                .param(conta.id().toString())
                .query(Integer.class).single();
    }

    private int inatividade(Conta conta) {
        return jdbc.sql("select max_inactive_interval from spring_session where principal_name = ?")
                .param(conta.id().toString())
                .query(Integer.class).single();
    }

    private static String corpoDoLogin(String identificador, String senha) {
        return "{\"identificador\":\"" + identificador + "\",\"senha\":\"" + senha + "\"}";
    }

    private static Cookie sessaoDe(MockHttpServletResponse resposta) {
        return resposta.getCookie("SESSION");
    }

    private static Map<String, Object> json(MockHttpServletResponse resposta) throws Exception {
        return JsonPath.read(corpo(resposta), "$");
    }

    private static String corpo(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    // Ano 2024, curso e identificação aleatórios: 12 dígitos, formato do IFPA.
    private static String novaMatricula() {
        return "2024" + ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L);
    }

    private static String novoEmail() {
        return "servidor." + ThreadLocalRandom.current().nextInt(1_000_000_000) + "@ifpa.edu.br";
    }

    private static String novoIp() {
        var r = ThreadLocalRandom.current();
        return "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
    }
}
