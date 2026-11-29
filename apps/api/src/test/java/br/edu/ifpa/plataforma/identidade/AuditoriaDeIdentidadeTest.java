package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.AtivarConta;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuditoriaDeIdentidadeTest {

    private static final String SENHA_VALIDA = "cavalo correto bateria grampo";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transacao;

    @Autowired
    EntityManager entityManager;

    @Autowired
    AtivarConta ativarConta;

    @MockitoBean
    EnvioDeEmailDeAtivacao envio;

    // Próprio de cada teste: encontra os eventos de cadastro, que não têm ator nem alvo.
    private final String ip = novoIp();

    @AfterEach
    void auditoriaSemDadosSensiveis() {
        ConferenciaDaAuditoria.nenhumDadoSensivel(jdbc);
    }

    @Test
    void cadastroDeAlunoRegistraOPedidoSemIdentificarQuemPediu() throws Exception {
        String matricula = novaMatricula();

        assertThat(solicitarAluno(matricula)).isEqualTo(202);

        conferirCadastroSolicitado("ALUNO");
        ConferenciaDaAuditoria.naoContem(jdbc, matricula);
    }

    @Test
    void cadastroDeServidorRegistraOPedidoSemIdentificarQuemPediu() throws Exception {
        String email = novoEmail();

        assertThat(solicitarServidor(email)).isEqualTo(202);

        conferirCadastroSolicitado("SERVIDOR");
        ConferenciaDaAuditoria.naoContem(jdbc, email);
    }

    @Test
    void pedidoParaContaExistenteNaoGeraEvento() throws Exception {
        String matricula = novaMatricula();
        jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, matricula, email, senha_hash, status)
                        values ('ALUNO', ?, ?, 'hash', 'ATIVA')
                        """)
                .params(matricula, matricula + "@aluno.ifpa.edu.br")
                .update();

        assertThat(solicitarAluno(matricula)).isEqualTo(202);

        assertThat(eventosDoIp()).isEmpty();
    }

    @Test
    void pedidoAcimaDoLimitePorMatriculaNaoGeraEvento() throws Exception {
        String matricula = novaMatricula();

        for (int i = 0; i < 4; i++) {
            assertThat(solicitarAluno(matricula)).isEqualTo(202);
        }

        assertThat(eventosDoIp()).hasSize(3);
    }

    @Test
    void ativacaoDeAlunoRegistraOUsuarioComoAtorEAlvo() throws Exception {
        String matricula = novaMatricula();
        solicitarAluno(matricula);
        String token = tokenEnviadoPara(matricula + "@aluno.ifpa.edu.br");

        assertThat(ativar(token, SENHA_VALIDA)).isEqualTo(201);

        conferirContaAtivada(matricula + "@aluno.ifpa.edu.br");
        ConferenciaDaAuditoria.naoContem(jdbc, token, TokenDeVerificacao.hashDe(token), SENHA_VALIDA, "$argon2");
    }

    @Test
    void ativacaoDeServidorRegistraOUsuarioComoAtorEAlvo() throws Exception {
        String email = novoEmail();
        solicitarServidor(email);
        String token = tokenEnviadoPara(email);

        assertThat(ativar(token, SENHA_VALIDA)).isEqualTo(201);

        conferirContaAtivada(email);
        ConferenciaDaAuditoria.naoContem(jdbc, token, TokenDeVerificacao.hashDe(token), SENHA_VALIDA, "$argon2");
    }

    @Test
    void ativacaoRecusadaNaoGeraEvento() throws Exception {
        solicitarAluno(novaMatricula());
        int antes = contasAtivadas();

        assertThat(ativar(TokenDeVerificacao.gerar().valor(), SENHA_VALIDA)).isEqualTo(400);

        assertThat(contasAtivadas()).isEqualTo(antes);
    }

    @Test
    void ativacaoQueFalhaDepoisDoRegistroDesfazOEvento() throws Exception {
        String matricula = novaMatricula();
        solicitarAluno(matricula);
        String token = tokenEnviadoPara(matricula + "@aluno.ifpa.edu.br");
        int antes = contasAtivadas();

        assertThatThrownBy(() -> transacao.executeWithoutResult(status -> {
            ativarConta.executar(token, SENHA_VALIDA);
            entityManager.flush();
            assertThat(contasAtivadas()).as("evento gravado antes da falha").isEqualTo(antes + 1);
            throw new IllegalStateException("falha depois do registro");
        })).hasMessage("falha depois do registro");

        assertThat(contasAtivadas()).isEqualTo(antes);
        assertThat(contasDe(matricula)).isZero();
        assertThat(pendentesDe(matricula)).isEqualTo(1);
    }

    @Test
    void falhaNoRegistroDesfazOCadastroENaoEnviaEmail() {
        String matricula = novaMatricula();
        String origemQueNaoCabe = "x".repeat(46);

        assertThatThrownBy(() -> solicitar("aluno", "{\"matricula\":\"" + matricula + "\"}", origemQueNaoCabe));

        assertThat(pendentesDe(matricula)).isZero();
        verifyNoInteractions(envio);
    }

    private void conferirCadastroSolicitado(String tipoConta) {
        assertThat(eventosDoIp()).singleElement().satisfies(evento -> {
            assertThat(evento)
                    .containsEntry("acao", "CADASTRO_SOLICITADO")
                    .containsEntry("resultado", "SUCESSO")
                    .containsEntry("ator_id", null)
                    .containsEntry("alvo_tipo", null)
                    .containsEntry("alvo_id", null);
            assertThat(evento.get("detalhes")).isEqualTo("{\"tipoConta\": \"" + tipoConta + "\"}");
        });
    }

    private void conferirContaAtivada(String email) {
        UUID usuario = jdbc.sql("select id from identidade.usuario where email = ?")
                .param(email)
                .query(UUID.class).single();
        Map<String, Object> evento = jdbc.sql("""
                        select acao, alvo_tipo, alvo_id, resultado, detalhes
                          from auditoria.evento_auditoria where ator_id = ?
                        """)
                .param(usuario)
                .query().singleRow();
        assertThat(evento)
                .containsEntry("acao", "CONTA_ATIVADA")
                .containsEntry("alvo_tipo", "USUARIO")
                .containsEntry("alvo_id", usuario)
                .containsEntry("resultado", "SUCESSO")
                .containsEntry("detalhes", null);
    }

    private List<Map<String, Object>> eventosDoIp() {
        return jdbc.sql("""
                        select acao, ator_id, alvo_tipo, alvo_id, resultado, detalhes::text as detalhes
                          from auditoria.evento_auditoria where origem_ip = ?
                        """)
                .param(ip)
                .query().listOfRows();
    }

    private int contasAtivadas() {
        return jdbc.sql("select count(*) from auditoria.evento_auditoria where acao = 'CONTA_ATIVADA'")
                .query(Integer.class).single();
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

    private int solicitarAluno(String matricula) throws Exception {
        return solicitar("aluno", "{\"matricula\":\"" + matricula + "\"}", ip);
    }

    private int solicitarServidor(String email) throws Exception {
        return solicitar("servidor", "{\"email\":\"" + email + "\"}", ip);
    }

    private int solicitar(String tipo, String corpo, String origem) throws Exception {
        return mvc.perform(post("/api/v1/auth/cadastro/" + tipo)
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(origem);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andReturn().getResponse().getStatus();
    }

    private String tokenEnviadoPara(String email) {
        var link = ArgumentCaptor.forClass(URI.class);
        verify(envio).enviar(eq(email), link.capture());
        return link.getValue().getFragment().substring("token=".length());
    }

    private int ativar(String token, String senha) throws Exception {
        return mvc.perform(post("/api/v1/auth/ativacao")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"senha\":\"" + senha + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    // Ano 2024, curso e identificação aleatórios: 12 dígitos, formato do IFPA.
    private static String novaMatricula() {
        return "2024" + ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L);
    }

    private static String novoEmail() {
        return "docente." + ThreadLocalRandom.current().nextInt(1_000_000_000) + "@ifpa.edu.br";
    }

    private static String novoIp() {
        var r = ThreadLocalRandom.current();
        return "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
    }
}
