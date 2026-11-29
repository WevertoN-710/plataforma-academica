package br.edu.ifpa.plataforma.identidade.dominio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class EmailDeServidorTest {

    private static final String DOMINIO = "ifpa.edu.br";

    @ParameterizedTest
    @ValueSource(strings = {"fulano.silva@ifpa.edu.br", "setor_ti-2@ifpa.edu.br", "a@ifpa.edu.br"})
    void aceitaODominioExato(String email) {
        assertThat(EmailDeServidor.valido(email, DOMINIO)).isTrue();
    }

    @Test
    void normalizaEspacosEMaiusculas() {
        assertThat(EmailDeServidor.de("  FULANO.Silva@IFPA.EDU.BR ", DOMINIO).valor())
                .isEqualTo("fulano.silva@ifpa.edu.br");
    }

    @ParameterizedTest
    @ValueSource(strings = {"x@gmail.com", "x@aluno.ifpa.edu.br", "x@campus.ifpa.edu.br",
            "x+teste@ifpa.edu.br", "@ifpa.edu.br", "x@ifpa.edu.br.com", "x@@ifpa.edu.br",
            "x@y@ifpa.edu.br", "ifpa.edu.br", "fulano silva@ifpa.edu.br", "joão@ifpa.edu.br", ""})
    void recusaForaDoFormato(String email) {
        assertThat(EmailDeServidor.valido(email, DOMINIO)).isFalse();
        assertThatIllegalArgumentException().isThrownBy(() -> EmailDeServidor.de(email, DOMINIO));
    }

    @Test
    void parteLocalDe1A64Caracteres() {
        assertThat(EmailDeServidor.valido("a".repeat(64) + "@ifpa.edu.br", DOMINIO)).isTrue();
        assertThat(EmailDeServidor.valido("a".repeat(65) + "@ifpa.edu.br", DOMINIO)).isFalse();
    }

    @Test
    void dominioVemDoParametro() {
        assertThat(EmailDeServidor.valido("x@outro.edu.br", "outro.edu.br")).isTrue();
        assertThat(EmailDeServidor.valido("x@ifpa.edu.br", "outro.edu.br")).isFalse();
    }

    @Test
    void recusaNulo() {
        assertThat(EmailDeServidor.valido(null, DOMINIO)).isFalse();
    }

    @Test
    void parteLocal() {
        assertThat(new EmailDeServidor("fulano.silva@ifpa.edu.br").parteLocal()).isEqualTo("fulano.silva");
    }
}
