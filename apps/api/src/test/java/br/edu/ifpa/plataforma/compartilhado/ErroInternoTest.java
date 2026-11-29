package br.edu.ifpa.plataforma.compartilhado;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

// Servidor real: o MockMvc não faz o encaminhamento de erro.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ErroInternoTest {

    @LocalServerPort
    int porta;

    @MockitoBean
    UserDetailsService usuarios;

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "text/html", "*/*"})
    void falhaInternaResponde500GenericoSemDetalhesDaExcecao(String aceita) throws Exception {
        when(usuarios.loadUserByUsername(any()))
                .thenThrow(new IllegalArgumentException("segredo-interno jdbc:postgresql://banco"));
        String csrf = UUID.randomUUID().toString();

        HttpResponse<String> resposta = enviar(HttpRequest.newBuilder(uri("/api/v1/auth/login"))
                .header("Accept", aceita)
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + csrf)
                .header("X-XSRF-TOKEN", csrf)
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"identificador":"202412345678","senha":"uma senha qualquer"}""")));

        assertThat(resposta.statusCode()).isEqualTo(500);
        assertThat(resposta.headers().firstValue("Content-Type")).hasValueSatisfying(
                tipo -> assertThat(tipo).startsWith("application/problem+json"));
        Map<String, Object> corpo = JsonPath.read(resposta.body(), "$");
        assertThat(corpo).containsOnly(
                Map.entry("type", "about:blank"),
                Map.entry("title", "Internal Server Error"),
                Map.entry("status", 500),
                Map.entry("detail", "Erro interno. Tente novamente mais tarde."));
        assertThat(resposta.body())
                .doesNotContain("segredo-interno", "jdbc", "Exception", "br.edu", "202412345678");
        assertThat(resposta.headers().allValues("Set-Cookie")).noneMatch(c -> c.startsWith("SESSION="));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/error", "/error?status=500", "/error/"})
    void acessoDiretoAoErroContinuaNegado(String caminho) throws Exception {
        HttpResponse<String> resposta = enviar(HttpRequest.newBuilder(uri(caminho)).GET());

        assertThat(resposta.statusCode()).isEqualTo(401);
        assertThat(resposta.body()).contains("É preciso entrar").doesNotContain("Erro interno");
    }

    // O encaminhamento liberado não abre as rotas protegidas.
    @Test
    void rotaProtegidaContinuaNegada() throws Exception {
        assertThat(enviar(HttpRequest.newBuilder(uri("/api/v1/me")).GET()).statusCode()).isEqualTo(401);
        assertThat(enviar(HttpRequest.newBuilder(uri("/nao-existe")).GET()).statusCode()).isEqualTo(401);
    }

    private URI uri(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }

    private static HttpResponse<String> enviar(HttpRequest.Builder requisicao) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
