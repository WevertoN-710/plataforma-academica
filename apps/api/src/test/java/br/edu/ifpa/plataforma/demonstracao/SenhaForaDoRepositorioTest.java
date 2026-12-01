package br.edu.ifpa.plataforma.demonstracao;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * A senha de demonstração não aparece em nenhum arquivo do repositório (rastreado ou novo,
 * ainda não ignorado). Como a senha não está no código, o teste a lê da variável de
 * ambiente {@code DEMO_SENHA}: rode a suíte com ela definida, como no dia da carga. Sem a
 * variável, o teste é ignorado.
 */
class SenhaForaDoRepositorioTest {

    @Test
    void senhaDeDemonstracaoNaoApareceEmNenhumArquivo() throws Exception {
        String senha = System.getenv("DEMO_SENHA");
        assumeTrue(senha != null && !senha.isBlank(), "DEMO_SENHA não definida");
        byte[] procurada = senha.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);

        Path raiz = raizDoRepositorio();
        List<String> arquivos = arquivosDoRepositorio(raiz);
        assertThat(arquivos).as("arquivos do repositório").hasSizeGreaterThan(100);

        List<String> comASenha = new ArrayList<>();
        for (String arquivo : arquivos) {
            Path caminho = raiz.resolve(arquivo);
            if (Files.isRegularFile(caminho) && contem(minusculas(Files.readAllBytes(caminho)), procurada)) {
                comASenha.add(arquivo);
            }
        }
        assertThat(comASenha).as("arquivos que contêm a senha de demonstração").isEmpty();
    }

    private static Path raizDoRepositorio() throws IOException, InterruptedException {
        return Path.of(git(Path.of("."), "rev-parse", "--show-toplevel").getFirst().strip());
    }

    private static List<String> arquivosDoRepositorio(Path raiz) throws IOException, InterruptedException {
        // Sem aspas nem escapes nos nomes com acento.
        return git(raiz, "-c", "core.quotepath=false", "ls-files", "--cached", "--others", "--exclude-standard");
    }

    private static List<String> git(Path pasta, String... argumentos) throws IOException, InterruptedException {
        var comando = new ArrayList<String>();
        comando.add("git");
        comando.addAll(List.of(argumentos));
        Process processo = new ProcessBuilder(comando).directory(pasta.toFile()).redirectErrorStream(true).start();
        List<String> linhas = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                .lines().toList();
        assertThat(processo.waitFor()).as("git " + String.join(" ", argumentos)).isZero();
        return linhas;
    }

    // Só ASCII: basta para comparar sem diferenciar maiúsculas.
    private static byte[] minusculas(byte[] conteudo) {
        byte[] copia = conteudo.clone();
        for (int i = 0; i < copia.length; i++) {
            if (copia[i] >= 'A' && copia[i] <= 'Z') {
                copia[i] = (byte) (copia[i] + 32);
            }
        }
        return copia;
    }

    private static boolean contem(byte[] conteudo, byte[] procurada) {
        externo:
        for (int i = 0; i <= conteudo.length - procurada.length; i++) {
            for (int j = 0; j < procurada.length; j++) {
                if (conteudo[i + j] != procurada[j]) {
                    continue externo;
                }
            }
            return true;
        }
        return false;
    }
}
