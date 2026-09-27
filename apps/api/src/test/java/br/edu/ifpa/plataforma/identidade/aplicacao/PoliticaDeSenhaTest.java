package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PoliticaDeSenhaTest {

    private static final String MATRICULA = "202438305309";

    private final PoliticaDeSenha politica = new PoliticaDeSenha();

    @Test
    void aceitaDe12A128Caracteres() {
        assertThatCode(() -> politica.validar("a".repeat(11) + "b", MATRICULA)).doesNotThrowAnyException();
        assertThatCode(() -> politica.validar("a".repeat(127) + "b", MATRICULA)).doesNotThrowAnyException();
    }

    @Test
    void recusaForaDoTamanho() {
        assertThatThrownBy(() -> politica.validar("a".repeat(10) + "b", MATRICULA))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("entre 12 e 128");
        assertThatThrownBy(() -> politica.validar("a".repeat(128) + "b", MATRICULA))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("entre 12 e 128");
        assertThatThrownBy(() -> politica.validar(null, MATRICULA))
                .isInstanceOf(SenhaInvalida.class);
    }

    @Test
    void contaCaracteresENaoUnidadesUtf16() {
        // 12 emojis ocupam 24 unidades UTF-16, mas são 12 caracteres.
        assertThatCode(() -> politica.validar("😀".repeat(12), null)).doesNotThrowAnyException();
    }

    @Test
    void naoExigeComposicao() {
        assertThatCode(() -> politica.validar("so letras minusculas", MATRICULA)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"qwerty123456", "QWERTY123456", "1qaz2wsx3edc"})
    void recusaSenhaComumSemDiferenciarMaiusculas(String senha) {
        assertThatThrownBy(() -> politica.validar(senha, MATRICULA))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("mais usadas");
    }

    @Test
    void recusaSenhaQueContemAMatricula() {
        assertThatThrownBy(() -> politica.validar("minha" + MATRICULA + "!", MATRICULA))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("matrícula");
    }

    @Test
    void semMatriculaNaoHaRegraDeMatricula() {
        assertThatCode(() -> politica.validar("minha" + MATRICULA + "!", null)).doesNotThrowAnyException();
    }
}
