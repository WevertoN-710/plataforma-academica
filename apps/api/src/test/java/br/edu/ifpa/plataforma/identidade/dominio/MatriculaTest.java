package br.edu.ifpa.plataforma.identidade.dominio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MatriculaTest {

    private static final Pattern FORMATO_IFPA = Pattern.compile("^[0-9]{11,12}$");
    private static final Year ANO_ATUAL = Year.of(2026);

    @ParameterizedTest
    @ValueSource(strings = {
            "202438305309",  // superior
            "20172103138",   // técnico
            "200038305309",  // primeiro ano aceito
            "202738305309"   // ano seguinte ao atual
    })
    void aceitaMatriculasNoFormatoDoIfpa(String valor) {
        assertThat(Matricula.valida(valor, FORMATO_IFPA, ANO_ATUAL)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2024383053",     // 10 dígitos
            "2024383053091",  // 13 dígitos
            "20243830530A",   // com letra
            "199938305309",   // antes de 2000
            "209938305309",   // muito no futuro
            "202838305309",   // dois anos à frente
            ""
    })
    void recusaMatriculasForaDoFormato(String valor) {
        assertThat(Matricula.valida(valor, FORMATO_IFPA, ANO_ATUAL)).isFalse();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Matricula.de(valor, FORMATO_IFPA, ANO_ATUAL));
    }

    @Test
    void recusaNulo() {
        assertThat(Matricula.valida(null, FORMATO_IFPA, ANO_ATUAL)).isFalse();
    }

    @Test
    void anoDeIngressoAcompanhaOAnoAtual() {
        assertThat(Matricula.valida("202838305309", FORMATO_IFPA, Year.of(2027))).isTrue();
    }

    @Test
    void emailInstitucionalSaiDaMatricula() {
        assertThat(Matricula.de(" 202438305309 ", FORMATO_IFPA, ANO_ATUAL).emailInstitucional())
                .isEqualTo("202438305309@aluno.ifpa.edu.br");
    }
}
