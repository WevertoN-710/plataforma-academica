package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import javax.sql.DataSource;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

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
class CadastroAlunoTest {

    private static final String ROTA = "/api/v1/auth/cadastro/aluno";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    DataSource dataSource;

    @MockitoBean
    EnvioDeEmailDeAtivacao envio;

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
    }

    @Test
    void tokenEhGuardadoSomenteComoHash() throws Exception {
        String matricula = novaMatricula();

        assertThat(solicitar(matricula, novoIp()).getStatus()).isEqualTo(202);

        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio).enviar(eq(matricula + "@aluno.ifpa.edu.br"), link.capture());
        String token = link.getValue().getFragment().substring("token=".length());
        assertThat(token).hasSizeGreaterThanOrEqualTo(43); // 32 bytes em base64url

        Map<String, Object> linha = jdbc.sql("""
                        select token_hash, extract(epoch from expira_em - criado_em) as validade
                          from identidade.cadastro_pendente where matricula = ?
                        """)
                .param(matricula)
                .query().singleRow();
        assertThat(linha.get("token_hash")).isEqualTo(sha256(token)).isNotEqualTo(token);
        assertThat(((Number) linha.get("validade")).longValue()).isEqualTo(30 * 60);

        Integer comTokenEmClaro = jdbc.sql("""
                        select count(*) from identidade.cadastro_pendente c
                         where position(? in c::text) > 0
                        """)
                .param(token)
                .query(Integer.class).single();
        assertThat(comTokenEmClaro).isZero();
    }

    @Test
    void respostaEhIdenticaParaMatriculaNovaEJaCadastrada() throws Exception {
        String cadastrada = novaMatricula();
        jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, matricula, email, senha_hash, status)
                        values ('ALUNO', ?, ?, 'hash', 'ATIVA')
                        """)
                .params(cadastrada, cadastrada + "@aluno.ifpa.edu.br")
                .update();
        String nova = novaMatricula();

        MockHttpServletResponse paraCadastrada = solicitar(cadastrada, novoIp());
        MockHttpServletResponse paraNova = solicitar(nova, novoIp());

        assertThat(paraCadastrada.getStatus()).isEqualTo(paraNova.getStatus()).isEqualTo(202);
        assertThat(paraCadastrada.getContentAsString()).isEqualTo(paraNova.getContentAsString());
        assertThat(paraCadastrada.getContentType()).isEqualTo(paraNova.getContentType());
        verify(envio, never()).enviar(eq(cadastrada + "@aluno.ifpa.edu.br"), any());
        assertThat(pendentesDe(cadastrada)).isZero();
    }

    @Test
    void emailEhEnviadoUmaUnicaVez() throws Exception {
        String matricula = novaMatricula();

        solicitar(matricula, novoIp());

        verify(envio, times(1)).enviar(any(), any());
    }

    @Test
    void novoPedidoSubstituiOCadastroPendenteAnterior() throws Exception {
        String matricula = novaMatricula();
        String ip = novoIp();

        solicitar(matricula, ip);
        solicitar(matricula, ip);

        assertThat(pendentesDe(matricula)).isEqualTo(1);
    }

    @Test
    void pedidosSimultaneosParaAMesmaMatriculaGeramUmCadastroEUmEmail() throws Exception {
        String matricula = novaMatricula();
        String email = matricula + "@aluno.ifpa.edu.br";
        var executor = Executors.newFixedThreadPool(2);
        MockHttpServletResponse primeira;
        MockHttpServletResponse segunda;

        // Inserção não confirmada com a mesma matrícula: os dois pedidos passam pela
        // exclusão do anterior e param no índice único esperando por ela. Quando ela é
        // desfeita, os dois estão dentro da transação ao mesmo tempo: um grava e o outro
        // esbarra no índice.
        try (Connection bloqueio = dataSource.getConnection()) {
            bloqueio.setAutoCommit(false);
            try (var insercao = bloqueio.prepareStatement("""
                    insert into identidade.cadastro_pendente (tipo_conta, email, matricula, token_hash, expira_em)
                    values ('ALUNO', ?, ?, 'bloqueio-do-teste', now() + interval '30 minutes')
                    """)) {
                insercao.setString(1, email);
                insercao.setString(2, matricula);
                insercao.executeUpdate();
            }
            Future<MockHttpServletResponse> a = executor.submit(() -> solicitar(matricula, novoIp()));
            Future<MockHttpServletResponse> b = executor.submit(() -> solicitar(matricula, novoIp()));
            aguardarSessoesBloqueadas(2);
            bloqueio.rollback();

            primeira = a.get(10, TimeUnit.SECONDS);
            segunda = b.get(10, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        assertThat(primeira.getStatus()).isEqualTo(segunda.getStatus()).isEqualTo(202);
        assertThat(primeira.getContentAsString()).isEqualTo(segunda.getContentAsString());
        assertThat(pendentesDe(matricula)).isEqualTo(1);
        verify(envio, times(1)).enviar(eq(email), any());
    }

    @Test
    void limitePorMatriculaNaoMudaAResposta() throws Exception {
        String matricula = novaMatricula();
        List<String> corpos = new java.util.ArrayList<>();

        for (int i = 0; i < 4; i++) {
            MockHttpServletResponse resposta = solicitar(matricula, novoIp());
            assertThat(resposta.getStatus()).isEqualTo(202);
            corpos.add(resposta.getContentAsString());
        }

        assertThat(corpos).containsOnly(corpos.getFirst());
        verify(envio, times(3)).enviar(any(), any());
    }

    @Test
    void limitePorIpResponde429() throws Exception {
        String ip = novoIp();
        for (int i = 0; i < 10; i++) {
            assertThat(solicitar(novaMatricula(), ip).getStatus()).isEqualTo(202);
        }

        assertThat(solicitar(novaMatricula(), ip).getStatus()).isEqualTo(429);
    }

    @ParameterizedTest
    @ValueSource(strings = {"202438305309", "20172103138"})
    void matriculasReaisSaoAceitas(String matricula) throws Exception {
        assertThat(solicitar(matricula, novoIp()).getStatus()).isEqualTo(202);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2024383053", "2024383053091", "20243830530A", "199938305309",
            "209938305309", "abc@x.com"})
    void matriculaInvalidaResponde400(String matricula) throws Exception {
        assertThat(solicitar(matricula, novoIp()).getStatus()).isEqualTo(400);
        verifyNoInteractions(envio);
    }

    @Test
    void semTokenCsrfEhRecusado() throws Exception {
        var resposta = mvc.perform(post(ROTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"" + novaMatricula() + "\"}"))
                .andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(403);
        verifyNoInteractions(envio);
    }

    private MockHttpServletResponse solicitar(String matricula, String ip) throws Exception {
        return mvc.perform(post(ROTA)
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(ip);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"" + matricula + "\"}"))
                .andReturn().getResponse();
    }

    private void aguardarSessoesBloqueadas(int quantidade) throws InterruptedException {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < limite) {
            int bloqueadas = jdbc.sql("""
                            select count(*) from pg_stat_activity
                             where datname = current_database() and wait_event_type = 'Lock'
                            """)
                    .query(Integer.class).single();
            if (bloqueadas >= quantidade) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Os pedidos não chegaram ao índice único a tempo");
    }

    private int pendentesDe(String matricula) {
        return jdbc.sql("select count(*) from identidade.cadastro_pendente where matricula = ?")
                .param(matricula)
                .query(Integer.class).single();
    }

    // Ano 2024, curso e identificação aleatórios: 12 dígitos, formato do IFPA.
    private static String novaMatricula() {
        return "2024" + ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L);
    }

    private static String novoIp() {
        var r = ThreadLocalRandom.current();
        return "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
    }

    private static String sha256(String valor) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.US_ASCII)));
    }
}
