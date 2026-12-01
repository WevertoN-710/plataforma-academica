package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.RelogioAjustavel;
import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeSenha;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RecuperacaoSenhaTest {

    private static final String SENHA = "cavalo correto bateria grampo";
    private static final String NOVA_SENHA = "girassol azul no fim da tarde";
    private static final String ERRADA = "senha errada qualquer";
    private static final String LINK_INVALIDO = "Link de recuperação inválido ou expirado.";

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
    PasswordEncoder encoder;

    @MockitoBean
    EnvioDeEmailDeSenha envio;

    // Próprio de cada teste: limites por IP e eventos de auditoria não se misturam.
    private final String ip = novoIp();

    @AfterEach
    void reiniciarRelogio() {
        relogio.reiniciar();
    }

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
        ConferenciaDaAuditoria.naoContem(jdbc, SENHA, NOVA_SENHA);
    }

    // --- pedido de recuperação ---

    @Test
    void respostaEhIdenticaExistaOuNaoAContaEEmailSaiSoParaAExistente() throws Exception {
        Conta aluno = novoAluno();

        List<MockHttpServletResponse> respostas = List.of(
                solicitar(aluno.matricula()),
                solicitar(novaMatricula()),
                solicitar(novoEmail()),
                solicitar("nem-matricula-nem-email"),
                enviarSolicitacao("{}"));

        MockHttpServletResponse primeira = respostas.getFirst();
        assertThat(primeira.getStatus()).isEqualTo(202);
        assertThat(respostas).allSatisfy(resposta -> {
            assertThat(resposta.getStatus()).isEqualTo(202);
            assertThat(corpo(resposta)).isEqualTo(corpo(primeira));
            assertThat(resposta.getHeaderNames()).containsExactlyInAnyOrderElementsOf(primeira.getHeaderNames());
        });
        verify(envio, times(1)).enviarLinkDeRecuperacao(any(), any());
        verify(envio).enviarLinkDeRecuperacao(eq(aluno.email()), any());
    }

    @Test
    void servidorRecebeOLinkPeloEmail() throws Exception {
        Conta servidor = novoServidor();

        solicitar(servidor.email().toUpperCase());

        verify(envio).enviarLinkDeRecuperacao(eq(servidor.email()), any());
    }

    @Test
    void contaSuspensaRecebe202ENenhumEmail() throws Exception {
        Conta suspensa = novoAluno();
        mudarStatus(suspensa, "SUSPENSA");

        assertThat(solicitar(suspensa.matricula()).getStatus()).isEqualTo(202);

        verify(envio, never()).enviarLinkDeRecuperacao(any(), any());
        assertThat(tokensDe(suspensa)).isZero();
    }

    @Test
    void tokenEhGuardadoSomenteComoHashEValeTrintaMinutos() throws Exception {
        Conta aluno = novoAluno();

        String token = tokenDoLink(aluno);

        Map<String, Object> linha = jdbc.sql("""
                        select token_hash, finalidade, usado_em,
                               extract(epoch from expira_em - now()) as segundos
                          from identidade.token_verificacao where usuario_id = ?
                        """)
                .param(aluno.id()).query().singleRow();
        assertThat(linha.get("token_hash")).isNotEqualTo(token).asString().hasSize(64);
        assertThat(linha).containsEntry("finalidade", "RECUPERACAO").containsEntry("usado_em", null);
        assertThat(((Number) linha.get("segundos")).doubleValue()).isBetween(29 * 60.0, 30 * 60.0);
    }

    @Test
    void segundoPedidoInvalidaOTokenDoPrimeiro() throws Exception {
        Conta aluno = novoAluno();
        String primeiro = tokenDoLink(aluno);
        String segundo = tokenDoLink(aluno, 2);

        assertThat(confirmar(primeiro, NOVA_SENHA).getStatus()).isEqualTo(400);
        assertThat(confirmar(segundo, NOVA_SENHA).getStatus()).isEqualTo(204);
        assertThat(tokensDe(aluno)).isEqualTo(1);
    }

    @Test
    void comTresPedidosSeguidosSoOLinkDoUltimoValeMesmoDentroDaValidade() throws Exception {
        // Como no relato do teste externo: três pedidos com 30 s entre eles; o link do segundo
        // é usado logo depois do terceiro pedido.
        Conta aluno = novoAluno();
        String primeiro = tokenDoLink(aluno, 1);
        relogio.avancar(Duration.ofSeconds(33));
        String segundo = tokenDoLink(aluno, 2);
        relogio.avancar(Duration.ofSeconds(36));
        String terceiro = tokenDoLink(aluno, 3);
        relogio.avancar(Duration.ofSeconds(20));

        assertThat(confirmar(segundo, NOVA_SENHA).getStatus()).isEqualTo(400);
        assertThat(confirmar(primeiro, NOVA_SENHA).getStatus()).isEqualTo(400);
        assertThat(confirmar(terceiro, NOVA_SENHA).getStatus()).isEqualTo(204);
        assertThat(login(aluno.matricula(), NOVA_SENHA).getStatus()).isEqualTo(200);
    }

    @Test
    void limitePorIdentificadorNaoMudaARespostaENaoEnviaMaisEmails() throws Exception {
        Conta aluno = novoAluno();

        for (int i = 0; i < 3; i++) {
            assertThat(solicitar(aluno.matricula()).getStatus()).isEqualTo(202);
        }
        // Matrícula e e-mail do mesmo aluno contam juntos.
        assertThat(solicitar(aluno.email()).getStatus()).isEqualTo(202);

        verify(envio, times(3)).enviarLinkDeRecuperacao(any(), any());
    }

    @Test
    void limitePorIpResponde429() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertThat(solicitar(novaMatricula()).getStatus()).isEqualTo(202);
        }

        assertThat(solicitar(novaMatricula()).getStatus()).isEqualTo(429);
    }

    @Test
    void linkVemDaConfiguracaoMesmoComHostForjado() throws Exception {
        Conta aluno = novoAluno();

        mvc.perform(comCsrf(comIp(post("/api/v1/auth/recuperacao")))
                        .header("Host", "atacante.example")
                        .header("X-Forwarded-Host", "atacante.example")
                        .header("X-Forwarded-Proto", "https")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDaSolicitacao(aluno.matricula())))
                .andReturn();

        URI link = linkEnviado(aluno, 1);
        assertThat(link.toString()).startsWith("http://localhost:5173/recuperar-senha#token=");
        assertThat(link.getQuery()).isNull();
    }

    @Test
    void semTokenCsrfEhRecusado() throws Exception {
        Conta aluno = novoAluno();

        int pedido = mvc.perform(comIp(post("/api/v1/auth/recuperacao"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDaSolicitacao(aluno.matricula())))
                .andReturn().getResponse().getStatus();
        int confirmacao = mvc.perform(comIp(post("/api/v1/auth/recuperacao/confirmacao"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoDaConfirmacao("qualquer", NOVA_SENHA)))
                .andReturn().getResponse().getStatus();

        assertThat(pedido).isEqualTo(403);
        assertThat(confirmacao).isEqualTo(403);
        verify(envio, never()).enviarLinkDeRecuperacao(any(), any());
    }

    // --- confirmação ---

    @Test
    void confirmacaoTrocaASenhaMarcaOTokenEEncerraTodasAsSessoes() throws Exception {
        Conta aluno = novoAluno();
        Cookie primeira = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie segunda = sessaoDe(login(aluno.email(), SENHA));
        String token = tokenDoLink(aluno);

        MockHttpServletResponse resposta = confirmar(token, NOVA_SENHA);

        assertThat(resposta.getStatus()).isEqualTo(204);
        assertThat(me(primeira).getStatus()).isEqualTo(401);
        assertThat(me(segunda).getStatus()).isEqualTo(401);
        assertThat(sessoesNoBanco(aluno)).isZero();
        assertThat(jdbc.sql("select usado_em from identidade.token_verificacao where usuario_id = ?")
                .param(aluno.id()).query().singleValue()).isNotNull();
        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(401);
        assertThat(login(aluno.matricula(), NOVA_SENHA).getStatus()).isEqualTo(200);
        verify(envio).avisarSenhaAlterada(aluno.email());
    }

    @Test
    void tokenReutilizadoExpiradoOuInexistenteTemO400Identico() throws Exception {
        Conta usado = novoAluno();
        String reutilizado = tokenDoLink(usado);
        assertThat(confirmar(reutilizado, NOVA_SENHA).getStatus()).isEqualTo(204);
        Conta outro = novoAluno();
        String expirado = tokenDoLink(outro);
        relogio.avancar(Duration.ofMinutes(30));

        List<MockHttpServletResponse> respostas = List.of(
                confirmar(reutilizado, "outra senha bem comprida"),
                confirmar(expirado, NOVA_SENHA),
                confirmar("token-que-nunca-existiu", NOVA_SENHA),
                confirmar("", NOVA_SENHA),
                enviarConfirmacao("{}"));

        assertThat(respostas).allSatisfy(resposta -> {
            assertThat(resposta.getStatus()).isEqualTo(400);
            assertThat((String) JsonPath.read(corpo(resposta), "$.mensagem")).isEqualTo(LINK_INVALIDO);
            assertThat(corpo(resposta)).isEqualTo(corpo(respostas.getFirst()));
        });
        assertThat(login(outro.matricula(), SENHA).getStatus()).isEqualTo(200);
    }

    @Test
    void senhaFracaNaConfirmacaoResponde422EOTokenContinuaValendo() throws Exception {
        Conta aluno = novoAluno();
        String token = tokenDoLink(aluno);

        MockHttpServletResponse fraca = confirmar(token, "curta");
        MockHttpServletResponse comMatricula = confirmar(token, "minha matricula " + aluno.matricula());

        assertThat(fraca.getStatus()).isEqualTo(422);
        assertThat((String) JsonPath.read(corpo(fraca), "$.mensagem")).contains("entre 12 e 128");
        assertThat(comMatricula.getStatus()).isEqualTo(422);
        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(200);
        assertThat(confirmar(token, NOVA_SENHA).getStatus()).isEqualTo(204);
        verify(envio, times(1)).avisarSenhaAlterada(anyString());
    }

    @Test
    void contaSuspensaDepoisDoPedidoNaoRedefineASenha() throws Exception {
        Conta aluno = novoAluno();
        String token = tokenDoLink(aluno);
        mudarStatus(aluno, "SUSPENSA");

        assertThat(confirmar(token, NOVA_SENHA).getStatus()).isEqualTo(400);
        verify(envio, never()).avisarSenhaAlterada(any());
    }

    // Complemento à tarefa (ADR 0026, mitigação adotada).
    @Test
    void recuperacaoLiberaOLoginBloqueadoDaContaMasNaoOIpDeQuemErrou() throws Exception {
        Conta vitima = novoAluno();
        String atacante = novoIp();
        // Bloqueia a conta, pela matrícula e pelo e-mail, e depois esgota o limite do IP.
        falhar(vitima.matricula(), 3, atacante);
        falhar(vitima.email(), 2, atacante);
        for (int i = 0; i < 15; i++) {
            assertThat(login(novaMatricula(), ERRADA, atacante).getStatus()).isEqualTo(401);
        }
        assertThat(login(vitima.matricula(), SENHA, ip).getStatus()).isEqualTo(429);
        assertThat(login(vitima.email(), SENHA, ip).getStatus()).isEqualTo(429);

        assertThat(confirmar(tokenDoLink(vitima), NOVA_SENHA).getStatus()).isEqualTo(204);

        assertThat(login(vitima.matricula(), NOVA_SENHA, ip).getStatus()).isEqualTo(200);
        assertThat(login(vitima.email(), NOVA_SENHA, ip).getStatus()).isEqualTo(200);
        MockHttpServletResponse doAtacante = login(novoAluno().matricula(), SENHA, atacante);
        assertThat(doAtacante.getStatus()).isEqualTo(429);
        assertThat(Long.parseLong(doAtacante.getHeader("Retry-After"))).isBetween(1L, 15 * 60L);
    }

    @Test
    void pedidoDeRecuperacaoSemConfirmarNaoLiberaOLogin() throws Exception {
        Conta aluno = novoAluno();
        falhar(aluno.matricula(), 5, ip);
        tokenDoLink(aluno);

        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(429);
    }

    // --- alteração estando logado ---

    @Test
    void alteracaoComSenhaAtualErradaResponde400EContaParaOLimiteDoLogin() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));

        for (int i = 0; i < 5; i++) {
            MockHttpServletResponse resposta = alterar(sessao, ERRADA, NOVA_SENHA);
            assertThat(resposta.getStatus()).isEqualTo(400);
            assertThat((String) JsonPath.read(corpo(resposta), "$.mensagem")).isEqualTo("Senha atual incorreta.");
        }

        MockHttpServletResponse sexta = alterar(sessao, SENHA, NOVA_SENHA);
        assertThat(sexta.getStatus()).isEqualTo(429);
        assertThat(sexta.getHeader("Retry-After")).isNotBlank();
        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(429);
        assertThat(me(sessao).getStatus()).isEqualTo(200);
        verify(envio, never()).avisarSenhaAlterada(any());
    }

    @Test
    void falhasDoLoginTambemBloqueiamAAlteracao() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));
        falhar(aluno.email(), 5, novoIp());

        assertThat(alterar(sessao, SENHA, NOVA_SENHA).getStatus()).isEqualTo(429);
    }

    @Test
    void alteracaoCorretaEncerraAsOutrasSessoesEMantemAAtualComNovoIdentificador() throws Exception {
        Conta aluno = novoAluno();
        Cookie atual = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie outra = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie deOutroUsuario = sessaoDe(login(novoAluno().matricula(), SENHA));

        MockHttpServletResponse resposta = alterar(atual, SENHA, NOVA_SENHA);

        assertThat(resposta.getStatus()).isEqualTo(204);
        Cookie renovada = sessaoDe(resposta);
        assertThat(renovada).isNotNull();
        assertThat(renovada.getValue()).isNotEqualTo(atual.getValue());
        assertThat(json(me(renovada))).containsEntry("id", aluno.id().toString());
        assertThat(me(atual).getStatus()).isEqualTo(401);
        assertThat(me(outra).getStatus()).isEqualTo(401);
        assertThat(me(deOutroUsuario).getStatus()).isEqualTo(200);
        assertThat(sessoesNoBanco(aluno)).isEqualTo(1);
        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(401);
        assertThat(login(aluno.matricula(), NOVA_SENHA).getStatus()).isEqualTo(200);
        verify(envio).avisarSenhaAlterada(aluno.email());
    }

    @Test
    void novaSenhaFracaNaAlteracaoResponde422ENadaMuda() throws Exception {
        Conta aluno = novoAluno();
        Cookie sessao = sessaoDe(login(aluno.matricula(), SENHA));
        Cookie outra = sessaoDe(login(aluno.matricula(), SENHA));

        assertThat(alterar(sessao, SENHA, "curta").getStatus()).isEqualTo(422);

        assertThat(me(sessao).getStatus()).isEqualTo(200);
        assertThat(me(outra).getStatus()).isEqualTo(200);
        assertThat(login(aluno.matricula(), SENHA).getStatus()).isEqualTo(200);
    }

    @Test
    void alteracaoExigeSessaoECsrf() throws Exception {
        Cookie sessao = sessaoDe(login(novoAluno().matricula(), SENHA));
        String corpo = corpoDaAlteracao(SENHA, NOVA_SENHA);

        int semSessao = mvc.perform(comCsrf(put("/api/v1/auth/senha"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andReturn().getResponse().getStatus();
        int semCsrf = mvc.perform(put("/api/v1/auth/senha").cookie(sessao)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andReturn().getResponse().getStatus();

        assertThat(semSessao).isEqualTo(401);
        assertThat(semCsrf).isEqualTo(403);
    }

    // --- auditoria ---

    @Test
    void recuperacaoEAlteracaoSaoAuditadas() throws Exception {
        Conta aluno = novoAluno();
        solicitar(novaMatricula());   // inexistente: sem evento
        String token = tokenDoLink(aluno);
        confirmar(token, NOVA_SENHA);
        Cookie sessao = sessaoDe(login(aluno.matricula(), NOVA_SENHA));
        alterar(sessao, ERRADA, SENHA);
        alterar(sessao, NOVA_SENHA, SENHA);

        List<Map<String, Object>> eventos = jdbc.sql("""
                        select acao, resultado, ator_id, alvo_id, detalhes ->> 'motivo' as motivo
                          from auditoria.evento_auditoria where origem_ip = ? order by ocorrido_em
                        """)
                .param(ip).query().listOfRows();
        assertThat(eventos).extracting(evento -> evento.get("acao")).containsExactly(
                "RECUPERACAO_SOLICITADA", "SENHA_REDEFINIDA", "LOGIN_SUCESSO", "SENHA_ALTERACAO_FALHA",
                "SENHA_ALTERADA");
        assertThat(eventos.get(0)).containsEntry("ator_id", null).containsEntry("alvo_id", aluno.id());
        assertThat(eventos.get(1)).containsEntry("ator_id", aluno.id()).containsEntry("alvo_id", aluno.id());
        assertThat(eventos.get(3)).containsEntry("resultado", "FALHA").containsEntry("motivo", "CREDENCIAL")
                .containsEntry("ator_id", aluno.id());
        assertThat(eventos.get(4)).containsEntry("resultado", "SUCESSO").containsEntry("ator_id", aluno.id());
        ConferenciaDaAuditoria.naoContem(jdbc, aluno.matricula(), token);
    }

    // --- apoio ---

    private record Conta(UUID id, String matricula, String email) {
    }

    private Conta novoAluno() {
        String matricula = novaMatricula();
        return inserir("ALUNO", matricula, matricula + "@aluno.ifpa.edu.br");
    }

    private Conta novoServidor() {
        Conta servidor = inserir("SERVIDOR", null, novoEmail());
        jdbc.sql("insert into identidade.papel_usuario (usuario_id, papel) values (?, 'SERVIDOR')")
                .param(servidor.id()).update();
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

    private void mudarStatus(Conta conta, String status) {
        jdbc.sql("update identidade.usuario set status = ? where id = ?").params(status, conta.id()).update();
    }

    private int tokensDe(Conta conta) {
        return jdbc.sql("select count(*) from identidade.token_verificacao where usuario_id = ?")
                .param(conta.id()).query(Integer.class).single();
    }

    private String tokenDoLink(Conta conta) throws Exception {
        return tokenDoLink(conta, 1);
    }

    /** Pede a recuperação e devolve o token do pedido de número {@code numero} desta conta. */
    private String tokenDoLink(Conta conta, int numero) throws Exception {
        assertThat(solicitar(conta.matricula() != null ? conta.matricula() : conta.email()).getStatus())
                .isEqualTo(202);
        return linkEnviado(conta, numero).getFragment().substring("token=".length());
    }

    private URI linkEnviado(Conta conta, int envios) {
        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio, times(envios)).enviarLinkDeRecuperacao(eq(conta.email()), link.capture());
        return link.getValue();
    }

    private MockHttpServletResponse solicitar(String identificador) throws Exception {
        return enviarSolicitacao(corpoDaSolicitacao(identificador));
    }

    private MockHttpServletResponse enviarSolicitacao(String corpo) throws Exception {
        return mvc.perform(comCsrf(comIp(post("/api/v1/auth/recuperacao"), ip))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse confirmar(String token, String novaSenha) throws Exception {
        return enviarConfirmacao(corpoDaConfirmacao(token, novaSenha));
    }

    private MockHttpServletResponse enviarConfirmacao(String corpo) throws Exception {
        return mvc.perform(comCsrf(comIp(post("/api/v1/auth/recuperacao/confirmacao"), ip))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse alterar(Cookie sessao, String senhaAtual, String novaSenha) throws Exception {
        return mvc.perform(comCsrf(comIp(put("/api/v1/auth/senha"), ip)).cookie(sessao)
                        .contentType(MediaType.APPLICATION_JSON).content(corpoDaAlteracao(senhaAtual, novaSenha)))
                .andReturn().getResponse();
    }

    private void falhar(String identificador, int vezes, String origem) throws Exception {
        for (int i = 0; i < vezes; i++) {
            assertThat(login(identificador, ERRADA, origem).getStatus()).isEqualTo(401);
        }
    }

    private MockHttpServletResponse login(String identificador, String senha) throws Exception {
        return login(identificador, senha, ip);
    }

    private MockHttpServletResponse login(String identificador, String senha, String origem) throws Exception {
        return mvc.perform(comCsrf(comIp(post("/api/v1/auth/login"), origem))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identificador\":\"" + identificador + "\",\"senha\":\"" + senha + "\"}"))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse me(Cookie sessao) throws Exception {
        return mvc.perform(get("/api/v1/me").cookie(sessao)).andReturn().getResponse();
    }

    private MockHttpServletRequestBuilder comIp(MockHttpServletRequestBuilder requisicao) {
        return comIp(requisicao, ip);
    }

    private static MockHttpServletRequestBuilder comIp(MockHttpServletRequestBuilder requisicao, String origem) {
        return requisicao.with(request -> {
            request.setRemoteAddr(origem);
            return request;
        });
    }

    // Cookie e cabeçalho, como o frontend faz (ver LoginSessaoTest).
    private static MockHttpServletRequestBuilder comCsrf(MockHttpServletRequestBuilder requisicao) {
        String token = UUID.randomUUID().toString();
        return requisicao.cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token);
    }

    private int sessoesNoBanco(Conta conta) {
        return jdbc.sql("select count(*) from spring_session where principal_name = ?")
                .param(conta.id().toString()).query(Integer.class).single();
    }

    private static String corpoDaSolicitacao(String identificador) {
        return "{\"identificador\":\"" + identificador + "\"}";
    }

    private static String corpoDaConfirmacao(String token, String novaSenha) {
        return "{\"token\":\"" + token + "\",\"novaSenha\":\"" + novaSenha + "\"}";
    }

    private static String corpoDaAlteracao(String senhaAtual, String novaSenha) {
        return "{\"senhaAtual\":\"" + senhaAtual + "\",\"novaSenha\":\"" + novaSenha + "\"}";
    }

    private static Cookie sessaoDe(MockHttpServletResponse resposta) {
        return resposta.getCookie("SESSION");
    }

    private static Map<String, Object> json(MockHttpServletResponse resposta) throws Exception {
        return JsonPath.read(corpo(resposta), "$");
    }

    private static String corpo(MockHttpServletResponse resposta) throws Exception {
        return resposta.getContentAsString(StandardCharsets.UTF_8);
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
