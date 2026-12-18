package br.edu.ifpa.plataforma.demonstracao;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.demonstracao.aplicacao.CargaDeDemonstracao;
import br.edu.ifpa.plataforma.demonstracao.aplicacao.CargaRecusada;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Carga completa num banco novo: este contexto tem perfis próprios e, por isso, o seu
 * próprio contêiner, vazio. A carga roda na subida da aplicação.
 */
@SpringBootTest(properties = "DEMO_SENHA=" + CargaDeDemonstracaoTest.SENHA_DO_TESTE)
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "demo"})
@Import(TestcontainersConfiguration.class)
class CargaDeDemonstracaoTest {

    // Só deste teste; a senha real da demonstração nunca entra no repositório.
    static final String SENHA_DO_TESTE = "senha usada apenas neste teste automatizado";

    @Autowired
    JdbcClient jdbc;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    CargaDeDemonstracao carga;

    @Autowired
    MockMvc mvc;

    @Test
    void criaContasPerfisProjetosESolicitacoes() throws Exception {
        assertThat(contar("select count(*) from identidade.usuario where tipo_conta = 'SERVIDOR'")).isEqualTo(3);
        assertThat(contar("select count(*) from identidade.usuario where tipo_conta = 'ALUNO'")).isEqualTo(6);
        assertThat(contar("select count(*) from identidade.usuario where status <> 'ATIVA'")).isZero();
        assertThat(contar("select count(*) from identidade.papel_usuario where papel = 'SERVIDOR'")).isEqualTo(3);
        assertThat(jdbc.sql("select email from identidade.usuario where tipo_conta = 'SERVIDOR'")
                .query(String.class).list()).allMatch(email -> email.startsWith("demo.prof."));
        // Matrícula fictícia com o código do curso do aluno, e só cursos superiores.
        List<Map<String, Object>> alunos = jdbc.sql("""
                        select u.matricula, c.codigo, c.nivel from identidade.usuario u
                          join nucleo.perfil p on p.usuario_id = u.id
                          join nucleo.curso c on c.id = p.curso_id
                         where u.tipo_conta = 'ALUNO'""")
                .query().listOfRows();
        assertThat(alunos).hasSize(6).allSatisfy(aluno -> {
            assertThat((String) aluno.get("matricula")).matches("2024[0-9]{3}900[0-9]{2}")
                    .startsWith("2024" + aluno.get("codigo"));
            assertThat(aluno.get("nivel")).isEqualTo("SUPERIOR");
        });
        assertThat(alunos.stream().map(aluno -> aluno.get("codigo")).distinct().count()).isGreaterThan(1);

        // Perfis com 4 a 8 competências cada.
        List<Integer> porPerfil = jdbc.sql("""
                        select count(pc.competencia_id) from nucleo.perfil p
                          left join nucleo.perfil_competencia pc on pc.usuario_id = p.usuario_id
                         group by p.usuario_id""")
                .query(Integer.class).list();
        assertThat(porPerfil).hasSize(9).allMatch(quantidade -> quantidade >= 4 && quantidade <= 8);

        assertThat(contar("select count(*) from pesquisa.projeto")).isBetween(6, 8);
        assertThat(contar("select count(*) from pesquisa.projeto where modalidade = 'EXTENSAO'")).isPositive();
        assertThat(contar("select count(*) from pesquisa.projeto where modalidade = 'PESQUISA'")).isPositive();
        assertThat(contar("select count(*) from nucleo.oportunidade where status = 'ENCERRADA'")).isEqualTo(1);
        assertThat(contar("select count(distinct vagas) from nucleo.oportunidade")).isGreaterThan(1);
        assertThat(contar("select count(*) from nucleo.solicitacao where status = 'PENDENTE'")).isGreaterThan(1);
        assertThat(contar("select count(*) from nucleo.solicitacao where status = 'ACEITA'")).isEqualTo(1);
        assertThat(contar("select count(*) from nucleo.solicitacao where status = 'RECUSADA'")).isEqualTo(1);
        assertThat(contar("select count(*) from nucleo.participante where papel = 'MEMBRO'")).isEqualTo(1);
    }

    @Test
    void senhaGeradaComOMesmoEncoder() {
        List<String> hashes = jdbc.sql("select senha_hash from identidade.usuario").query(String.class).list();

        assertThat(hashes).hasSize(9).allMatch(hash -> hash.startsWith("$argon2id$"))
                .allMatch(hash -> encoder.matches(SENHA_DO_TESTE, hash));
    }

    @Test
    void feedDaAlunaDaDemonstracaoMostraCompatibilidadesDiferentes() throws Exception {
        UUID luana = jdbc.sql("select id from identidade.usuario where matricula = '202438390001'")
                .query(UUID.class).single();

        String feed = mvc.perform(get("/api/v1/feed").with(user(luana.toString()))).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        List<Integer> percentuais = JsonPath.read(feed, "$.itens[*].percentual");
        assertThat(percentuais).hasSizeGreaterThanOrEqualTo(3).first().isEqualTo(100);
        assertThat(percentuais.stream().distinct().count()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void segundaCargaRecusaPorqueOBancoJaTemContas() {
        Map<String, Integer> antes = Map.of("usuarios", contar("select count(*) from identidade.usuario"),
                "projetos", contar("select count(*) from pesquisa.projeto"));

        assertThatThrownBy(carga::carregar).isInstanceOf(CargaRecusada.class);

        assertThat(Map.of("usuarios", contar("select count(*) from identidade.usuario"),
                "projetos", contar("select count(*) from pesquisa.projeto"))).isEqualTo(antes);
    }

    private int contar(String sql) {
        return jdbc.sql(sql).query(Integer.class).single();
    }
}
