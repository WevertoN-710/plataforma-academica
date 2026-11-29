package br.edu.ifpa.plataforma.identidade.dominio;

import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin.Tipo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class IdentificadorDeLoginTest {

    @ParameterizedTest
    @CsvSource({
            "202438305309,                        MATRICULA, 202438305309",
            "' 202438305309 ',                    MATRICULA, 202438305309",
            "Fulano@IFPA.edu.br,                  EMAIL,     fulano@ifpa.edu.br",
            "202438305309@aluno.ifpa.edu.br,      EMAIL,     202438305309@aluno.ifpa.edu.br"})
    void reconheceENormaliza(String informado, Tipo tipo, String valor) {
        assertThat(IdentificadorDeLogin.de(informado)).isEqualTo(new IdentificadorDeLogin(tipo, valor));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"fulano", "2024a", "a@b@c", "a b@ifpa.edu.br", "nulo\u0000@ifpa.edu.br",
            "٢٠٢٤", "1234567890123456789012345678901"})
    void qualquerOutroFormatoEhInvalido(String informado) {
        assertThat(IdentificadorDeLogin.de(informado).tipo()).isEqualTo(Tipo.INVALIDO);
    }

    @Test
    void matriculaEEmailDoMesmoAlunoTemOMesmoValorCanonico() {
        assertThat(IdentificadorDeLogin.de("202438305309").canonico())
                .isEqualTo(IdentificadorDeLogin.de("202438305309@aluno.ifpa.edu.br").canonico());
    }

    @Test
    void naoApareceEmTexto() {
        assertThat(IdentificadorDeLogin.de("202438305309").toString()).doesNotContain("202438305309");
    }
}
