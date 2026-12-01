package br.edu.ifpa.plataforma.demonstracao;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.demonstracao.aplicacao.CargaDeDemonstracao;
import br.edu.ifpa.plataforma.identidade.ContasDeDemonstracao;
import br.edu.ifpa.plataforma.perfil.PerfisDeDemonstracao;
import br.edu.ifpa.plataforma.pesquisa.ProjetosDeDemonstracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Com o perfil {@code demo} sozinho, sem {@code dev}, nenhuma classe de demonstração existe:
 * a aplicação sobe normalmente e nada é carregado, mesmo com {@code DEMO_SENHA} definida.
 */
@SpringBootTest(properties = "DEMO_SENHA=senha usada apenas neste teste automatizado")
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class SoDemoSemDevTest {

    @Autowired
    ApplicationContext contexto;

    @Autowired
    JdbcClient jdbc;

    @Test
    void nenhumaClasseDeDemonstracaoExisteENadaECarregado() {
        for (Class<?> tipo : List.of(CargaDeDemonstracao.class, ContasDeDemonstracao.class,
                PerfisDeDemonstracao.class, ProjetosDeDemonstracao.class)) {
            assertThat(contexto.getBeanNamesForType(tipo)).as(tipo.getSimpleName()).isEmpty();
        }
        assertThat(jdbc.sql("select count(*) from identidade.usuario").query(Integer.class).single()).isZero();
    }
}
