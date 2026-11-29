package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.RelogioAjustavel;
import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import br.edu.ifpa.plataforma.identidade.aplicacao.LimpezaDeCadastrosExpirados;
import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AtivacaoContaTest {

    private static final String ROTA = "/api/v1/auth/ativacao";
    private static final String SENHA_VALIDA = "cavalo correto bateria grampo";
    private static final String LINK_INVALIDO = "Link de ativação inválido ou expirado.";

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

    @Autowired
    CadastroPendenteRepository pendentes;

    @Autowired
    LimpezaDeCadastrosExpirados limpeza;

    @MockitoBean
    EnvioDeEmailDeAtivacao envio;

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
    }

    @AfterEach
    void reiniciarRelogio() {
        relogio.reiniciar();
    }

    @Test
    void tokenESenhaValidosCriamAContaAtiva() throws Exception {
        String matricula = novaMatricula();
        String token = solicitarCadastro(matricula);

        MockHttpServletResponse resposta = ativar(token, SENHA_VALIDA);

        assertThat(resposta.getStatus()).isEqualTo(201);
        assertThat(resposta.getContentAsString())
                .doesNotContain(token, SENHA_VALIDA, "$argon2", matricula);
        Map<String, Object> conta = jdbc.sql("""
                        select tipo_conta, status, email, senha_hash
                          from identidade.usuario where matricula = ?
                        """)
                .param(matricula)
                .query().singleRow();
        assertThat(conta.get("tipo_conta")).isEqualTo("ALUNO");
        assertThat(conta.get("status")).isEqualTo("ATIVA");
        assertThat(conta.get("email")).isEqualTo(matricula + "@aluno.ifpa.edu.br");
        String hash = (String) conta.get("senha_hash");
        assertThat(hash).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(encoder.matches(SENHA_VALIDA, hash)).isTrue();
        assertThat(pendentesDe(matricula)).isZero();
    }

    @Test
    void tokenReutilizadoAposAtivacaoEhRecusado() throws Exception {
        String token = solicitarCadastro(novaMatricula());
        assertThat(ativar(token, SENHA_VALIDA).getStatus()).isEqualTo(201);

        MockHttpServletResponse segunda = ativar(token, SENHA_VALIDA);

        assertThat(segunda.getStatus()).isEqualTo(400);
        assertThat(mensagem(segunda)).isEqualTo(LINK_INVALIDO);
    }

    @Test
    void tokenExpiradoEhRecusado() throws Exception {
        String matricula = novaMatricula();
        String token = solicitarCadastro(matricula);
        relogio.avancar(Duration.ofMinutes(30));

        MockHttpServletResponse resposta = ativar(token, SENHA_VALIDA);

        assertThat(resposta.getStatus()).isEqualTo(400);
        assertThat(mensagem(resposta)).isEqualTo(LINK_INVALIDO);
        assertThat(contasDe(matricula)).isZero();
    }

    @Test
    void tokenInexistenteTemAMesmaRespostaDoExpirado() throws Exception {
        String expirado = solicitarCadastro(novaMatricula());
        relogio.avancar(Duration.ofMinutes(31));

        MockHttpServletResponse paraExpirado = ativar(expirado, SENHA_VALIDA);
        MockHttpServletResponse paraInexistente = ativar(TokenDeVerificacao.gerar().valor(), SENHA_VALIDA);

        assertThat(paraInexistente.getStatus()).isEqualTo(paraExpirado.getStatus()).isEqualTo(400);
        assertThat(paraInexistente.getContentAsString()).isEqualTo(paraExpirado.getContentAsString());
        assertThat(paraInexistente.getContentType()).isEqualTo(paraExpirado.getContentType());
    }

    @Test
    void tokenAusenteTemAMesmaRespostaDoInexistente() throws Exception {
        MockHttpServletResponse semToken = enviar("{\"senha\":\"" + SENHA_VALIDA + "\"}");
        MockHttpServletResponse inexistente = ativar(TokenDeVerificacao.gerar().valor(), SENHA_VALIDA);

        assertThat(semToken.getStatus()).isEqualTo(400);
        assertThat(semToken.getContentAsString()).isEqualTo(inexistente.getContentAsString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            curta123456            | entre 12 e 128 caracteres
            Qwerty123456           | mais usadas
            MATRICULA-minha-senha  | matrícula
            """)
    void senhaInvalidaResponde422ENaoConsomeOToken(String senha, String motivo) throws Exception {
        String matricula = novaMatricula();
        String token = solicitarCadastro(matricula);

        MockHttpServletResponse recusada = ativar(token, senha.replace("MATRICULA", matricula));

        assertThat(recusada.getStatus()).isEqualTo(422);
        assertThat(mensagem(recusada)).contains(motivo);
        assertThat(contasDe(matricula)).isZero();
        assertThat(pendentesDe(matricula)).isEqualTo(1);

        assertThat(ativar(token, SENHA_VALIDA).getStatus()).isEqualTo(201);
        assertThat(contasDe(matricula)).isEqualTo(1);
    }

    @Test
    void contaJaExistenteComAMesmaMatriculaRecusaEApagaOCadastroPendente() throws Exception {
        String matricula = novaMatricula();
        String token = solicitarCadastro(matricula);
        // Conta criada depois do pedido, como numa ativação concorrente.
        jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, matricula, email, senha_hash, status)
                        values ('ALUNO', ?, ?, 'hash', 'ATIVA')
                        """)
                .params(matricula, matricula + "@aluno.ifpa.edu.br")
                .update();

        MockHttpServletResponse resposta = ativar(token, SENHA_VALIDA);

        assertThat(resposta.getStatus()).isEqualTo(400);
        assertThat(mensagem(resposta)).isEqualTo(LINK_INVALIDO);
        assertThat(pendentesDe(matricula)).isZero();
        assertThat(contasDe(matricula)).isEqualTo(1);
    }

    @Test
    void senhaEmClaroNaoApareceEmNenhumaColunaDoBanco() throws Exception {
        String senha = "senha-rastreavel-" + ThreadLocalRandom.current().nextLong(1_000_000_000L);
        assertThat(ativar(solicitarCadastro(novaMatricula()), senha).getStatus()).isEqualTo(201);

        List<Map<String, Object>> tabelas = jdbc.sql("""
                        select table_schema, table_name from information_schema.tables
                         where table_type = 'BASE TABLE'
                           and table_schema not in ('pg_catalog', 'information_schema')
                        """)
                .query().listOfRows();
        assertThat(tabelas).extracting(t -> t.get("table_name")).contains("usuario", "cadastro_pendente");
        for (Map<String, Object> tabela : tabelas) {
            Integer comSenha = jdbc.sql("select count(*) from \"%s\".\"%s\" t where position(? in t::text) > 0"
                            .formatted(tabela.get("table_schema"), tabela.get("table_name")))
                    .param(senha)
                    .query(Integer.class).single();
            assertThat(comSenha).as("%s.%s", tabela.get("table_schema"), tabela.get("table_name")).isZero();
        }
    }

    @Test
    void semTokenCsrfEhRecusado() throws Exception {
        String matricula = novaMatricula();
        String token = solicitarCadastro(matricula);

        var resposta = mvc.perform(post(ROTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(token, SENHA_VALIDA)))
                .andReturn().getResponse();

        assertThat(resposta.getStatus()).isEqualTo(403);
        assertThat(contasDe(matricula)).isZero();
    }

    @Test
    void limpezaApagaApenasCadastrosExpirados() {
        String expirada = novaMatricula();
        String valida = novaMatricula();
        var agora = relogio.instant();
        pendentes.save(CadastroPendente.deAluno(new Matricula(expirada),
                TokenDeVerificacao.gerar().hash(), agora.minus(Duration.ofMinutes(31))));
        pendentes.save(CadastroPendente.deAluno(new Matricula(valida),
                TokenDeVerificacao.gerar().hash(), agora.minus(Duration.ofMinutes(29))));

        limpeza.executar();

        assertThat(pendentesDe(expirada)).isZero();
        assertThat(pendentesDe(valida)).isEqualTo(1);
    }

    // Faz o pedido de cadastro pela API e devolve o token do link enviado por e-mail.
    private String solicitarCadastro(String matricula) throws Exception {
        var resposta = mvc.perform(post("/api/v1/auth/cadastro/aluno")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(novoIp());
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"" + matricula + "\"}"))
                .andReturn().getResponse();
        assertThat(resposta.getStatus()).isEqualTo(202);

        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio).enviar(eq(matricula + "@aluno.ifpa.edu.br"), link.capture());
        return link.getValue().getFragment().substring("token=".length());
    }

    private MockHttpServletResponse ativar(String token, String senha) throws Exception {
        return enviar(corpo(token, senha));
    }

    private MockHttpServletResponse enviar(String corpo) throws Exception {
        return mvc.perform(post(ROTA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andReturn().getResponse();
    }

    private static String corpo(String token, String senha) {
        return "{\"token\":\"" + token + "\",\"senha\":\"" + senha + "\"}";
    }

    private static String mensagem(MockHttpServletResponse resposta) throws Exception {
        return JsonPath.read(resposta.getContentAsString(), "$.mensagem");
    }

    private int pendentesDe(String matricula) {
        return jdbc.sql("select count(*) from identidade.cadastro_pendente where matricula = ?")
                .param(matricula)
                .query(Integer.class).single();
    }

    private int contasDe(String matricula) {
        return jdbc.sql("select count(*) from identidade.usuario where matricula = ?")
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
}
