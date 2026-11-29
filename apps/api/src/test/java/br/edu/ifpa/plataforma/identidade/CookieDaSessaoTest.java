package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Servidor real: no MockMvc, o Spring Boot se comporta como em um WAR e ignora
// server.servlet.session.cookie.
class CookieDaSessaoTest {

    @Nested
    @SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
    @Import(TestcontainersConfiguration.class)
    class PorPadrao {

        @Test
        void cookieEhHttpOnlySameSiteESecure(@Autowired JdbcClient jdbc, @Autowired PasswordEncoder encoder,
                                             @LocalServerPort int porta)
                throws Exception {
            assertThat(cookieDoLogin(jdbc, encoder, porta))
                    .contains("; HttpOnly").contains("; SameSite=Lax").contains("; Secure");
        }
    }

    // O perfil dev desliga só o Secure, porque o ambiente local usa HTTP.
    @Nested
    @SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
    @ActiveProfiles("dev")
    @Import(TestcontainersConfiguration.class)
    class NoPerfilDev {

        @Test
        void cookieSoPerdeOSecure(@Autowired JdbcClient jdbc, @Autowired PasswordEncoder encoder,
                                  @LocalServerPort int porta)
                throws Exception {
            assertThat(cookieDoLogin(jdbc, encoder, porta))
                    .contains("; HttpOnly").contains("; SameSite=Lax").doesNotContain("Secure");
        }
    }

    private static String cookieDoLogin(JdbcClient jdbc, PasswordEncoder encoder, int porta) throws Exception {
        String email = "cookie." + UUID.randomUUID() + "@ifpa.edu.br";
        jdbc.sql("""
                        insert into identidade.usuario (tipo_conta, email, senha_hash, status)
                        values ('SERVIDOR', ?, ?, 'ATIVA')
                        """)
                .params(email, encoder.encode("cavalo correto bateria grampo"))
                .update();
        String csrf = UUID.randomUUID().toString();

        try (var http = HttpClient.newHttpClient()) {
            var resposta = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/v1/auth/login"))
                    .header("Content-Type", "application/json")
                    .header("Cookie", "XSRF-TOKEN=" + csrf)
                    .header("X-XSRF-TOKEN", csrf)
                    .POST(HttpRequest.BodyPublishers.ofString("""
                            {"identificador":"%s","senha":"cavalo correto bateria grampo"}""".formatted(email)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(resposta.statusCode()).isEqualTo(200);
            return resposta.headers().allValues("Set-Cookie").stream()
                    .filter(cookie -> cookie.startsWith("SESSION="))
                    .findFirst().orElseThrow();
        }
    }
}
