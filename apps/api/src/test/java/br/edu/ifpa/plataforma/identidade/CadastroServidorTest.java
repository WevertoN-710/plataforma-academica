package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CadastroServidorTest {

    private static final String ROTA = "/api/v1/auth/cadastro/servidor";
    private static final String SENHA_VALIDA = "cavalo correto bateria grampo";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @MockitoBean
    EnvioDeEmailDeAtivacao envio;

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
    }

    @Test
    void emailValidoRecebeOLinkDeAtivacao() throws Exception {
        String email = novoEmail("fulano.silva");

        assertThat(solicitar(email).getStatus()).isEqualTo(202);

        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio).enviar(eq(email), link.capture());
        assertThat(link.getValue().getPath()).isEqualTo("/cadastro/ativar");
        assertThat(link.getValue().getFragment()).startsWith("token=");
        Map<String, Object> pendente = jdbc.sql("""
                        select tipo_conta, matricula from identidade.cadastro_pendente where email = ?
                        """)
                .param(email)
                .query().singleRow();
        assertThat(pendente.get("tipo_conta")).isEqualTo("SERVIDOR");
        assertThat(pendente.get("matricula")).isNull();
    }

    @Test
    void emailEmMaiusculasEhNormalizadoParaOMesmoEndereco() throws Exception {
        String email = novoEmail("fulano");

        assertThat(solicitar(email).getStatus()).isEqualTo(202);
        assertThat(solicitar("  " + email.toUpperCase() + " ").getStatus()).isEqualTo(202);

        verify(envio, times(2)).enviar(eq(email), any());
        assertThat(pendentesDe(email)).isEqualTo(1);
    }

    static List<String> emailsForaDoFormato() {
        return List.of("x@gmail.com", "x@aluno.ifpa.edu.br", "x@campus.ifpa.edu.br",
                "x+teste@ifpa.edu.br", "@ifpa.edu.br", "a".repeat(65) + "@ifpa.edu.br");
    }

    @ParameterizedTest
    @MethodSource("emailsForaDoFormato")
    void emailForaDoFormatoResponde400(String email) throws Exception {
        assertThat(solicitar(email).getStatus()).isEqualTo(400);
        verifyNoInteractions(envio);
    }

    @Test
    void respostaEhIdenticaParaEmailNovoEJaCadastrado() throws Exception {
        String cadastrado = novoEmail("cadastrado");
        jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, email, senha_hash, status)
                        values ('SERVIDOR', ?, 'hash', 'ATIVA')
                        """)
                .param(cadastrado)
                .update();
        String novo = novoEmail("novo");

        MockHttpServletResponse paraCadastrado = solicitar(cadastrado);
        MockHttpServletResponse paraNovo = solicitar(novo);

        assertThat(paraCadastrado.getStatus()).isEqualTo(paraNovo.getStatus()).isEqualTo(202);
        assertThat(paraCadastrado.getContentAsString()).isEqualTo(paraNovo.getContentAsString());
        assertThat(paraCadastrado.getContentType()).isEqualTo(paraNovo.getContentType());
        verify(envio, never()).enviar(eq(cadastrado), any());
        assertThat(pendentesDe(cadastrado)).isZero();
    }

    @Test
    void ativacaoCriaServidorComOPapelServidor() throws Exception {
        String email = novoEmail("docente");
        String token = solicitarEObterToken(email);

        assertThat(ativar(token, SENHA_VALIDA).getStatus()).isEqualTo(201);

        Map<String, Object> conta = jdbc.sql("""
                        select id, tipo_conta, status, matricula, senha_hash
                          from identidade.usuario where email = ?
                        """)
                .param(email)
                .query().singleRow();
        assertThat(conta.get("tipo_conta")).isEqualTo("SERVIDOR");
        assertThat(conta.get("status")).isEqualTo("ATIVA");
        assertThat(conta.get("matricula")).isNull();
        assertThat((String) conta.get("senha_hash")).startsWith("$argon2id$");

        Map<String, Object> papel = jdbc.sql("""
                        select papel, curso_id, concedido_por, revogado_em
                          from identidade.papel_usuario where usuario_id = ?
                        """)
                .param(conta.get("id"))
                .query().singleRow();
        assertThat(papel.get("papel")).isEqualTo("SERVIDOR");
        assertThat(papel.get("curso_id")).isNull();
        assertThat(papel.get("concedido_por")).isNull();
        assertThat(papel.get("revogado_em")).isNull();
        assertThat(pendentesDe(email)).isZero();
    }

    @Test
    void senhaComAParteLocalDoEmailResponde422ENaoConsomeOToken() throws Exception {
        String email = novoEmail("ciclano");
        String parteLocal = email.substring(0, email.indexOf('@'));
        String token = solicitarEObterToken(email);

        MockHttpServletResponse recusada = ativar(token, "minha-senha-" + parteLocal);

        assertThat(recusada.getStatus()).isEqualTo(422);
        assertThat((String) JsonPath.read(recusada.getContentAsString(), "$.mensagem")).contains("e-mail");
        assertThat(ativar(token, SENHA_VALIDA).getStatus()).isEqualTo(201);
    }

    @Test
    void semTokenCsrfEhRecusado() throws Exception {
        var resposta = mvc.perform(post(ROTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + novoEmail("x") + "\"}"))
                .andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(403);
        verifyNoInteractions(envio);
    }

    private String solicitarEObterToken(String email) throws Exception {
        assertThat(solicitar(email).getStatus()).isEqualTo(202);
        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio).enviar(eq(email), link.capture());
        return link.getValue().getFragment().substring("token=".length());
    }

    private MockHttpServletResponse solicitar(String email) throws Exception {
        return mvc.perform(post(ROTA)
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(novoIp());
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse ativar(String token, String senha) throws Exception {
        return mvc.perform(post("/api/v1/auth/ativacao")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"senha\":\"" + senha + "\"}"))
                .andReturn().getResponse();
    }

    private int pendentesDe(String email) {
        return jdbc.sql("select count(*) from identidade.cadastro_pendente where email = ?")
                .param(email)
                .query(Integer.class).single();
    }

    // Sufixo aleatório: cada teste usa um endereço próprio.
    private static String novoEmail(String nome) {
        return nome + "." + ThreadLocalRandom.current().nextInt(1_000_000) + "@ifpa.edu.br";
    }

    private static String novoIp() {
        var r = ThreadLocalRandom.current();
        return "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
    }
}
