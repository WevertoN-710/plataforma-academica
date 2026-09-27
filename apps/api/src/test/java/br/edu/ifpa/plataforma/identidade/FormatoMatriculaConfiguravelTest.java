package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// Só matrículas de 12 dígitos (curso superior), para provar que o formato vem da configuração.
@SpringBootTest(properties = "plataforma.identidade.cadastro.formato-matricula=^[0-9]{12}$")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FormatoMatriculaConfiguravelTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EnvioDeEmailDeAtivacao envio;

    @Test
    void formatoVemDaConfiguracao() throws Exception {
        assertThat(status("202438305309")).isEqualTo(202);
        assertThat(status("20172103138")).isEqualTo(400);   // aceito pelo padrão, recusado aqui
    }

    @Test
    void anoDeIngressoContinuaConferido() throws Exception {
        assertThat(status("209938305309")).isEqualTo(400);
    }

    private int status(String matricula) throws Exception {
        return mvc.perform(post("/api/v1/auth/cadastro/aluno")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"" + matricula + "\"}"))
                .andReturn().getResponse().getStatus();
    }
}
