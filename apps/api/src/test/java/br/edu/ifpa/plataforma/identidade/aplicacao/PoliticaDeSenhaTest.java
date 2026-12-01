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
        assertThatCode(() -> politica.validar("a".repeat(11) + "b", MATRICULA, null)).doesNotThrowAnyException();
        assertThatCode(() -> politica.validar("a".repeat(127) + "b", MATRICULA, null)).doesNotThrowAnyException();
    }

    @Test
    void recusaForaDoTamanho() {
        assertThatThrownBy(() -> politica.validar("a".repeat(10) + "b", MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("entre 12 e 128");
        assertThatThrownBy(() -> politica.validar("a".repeat(128) + "b", MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("entre 12 e 128");
        assertThatThrownBy(() -> politica.validar(null, MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class);
    }

    @Test
    void contaCaracteresENaoUnidadesUtf16() {
        // 12 emojis ocupam 24 unidades UTF-16, mas são 12 caracteres.
        assertThatCode(() -> politica.validar("😀".repeat(12), null, null)).doesNotThrowAnyException();
    }

    @Test
    void naoExigeComposicao() {
        assertThatCode(() -> politica.validar("so letras minusculas", MATRICULA, null)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"qwerty123456", "QWERTY123456", "1qaz2wsx3edc"})
    void recusaSenhaComumSemDiferenciarMaiusculas(String senha) {
        assertThatThrownBy(() -> politica.validar(senha, MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("mais usadas");
    }

    @ParameterizedTest
    @ValueSource(strings = {"senha1234567", "Senha1234567", "SENHA1234567", "minhasenha123", "123456789012",
            "mudar1234567", "flamengo1234", "Paysandu2026", "brasil@123456", "IFPATUCURUI123", "tucurui12345",
            "aluno1234567", "professor123"})
    void recusaSenhaComumEmPortuguesSemDiferenciarMaiusculas(String senha) {
        assertThatThrownBy(() -> politica.validar(senha, MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("mais usadas");
    }

    @Test
    void aceitaFraseForte() {
        assertThatCode(() -> politica.validar("o rio tocantins amanheceu cheio de botos", MATRICULA,
                "fulano.silva@ifpa.edu.br")).doesNotThrowAnyException();
    }

    @Test
    void recusaSenhaQueContemAMatricula() {
        assertThatThrownBy(() -> politica.validar("minha" + MATRICULA + "!", MATRICULA, null))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("matrícula");
    }

    @Test
    void semMatriculaNaoHaRegraDeMatricula() {
        assertThatCode(() -> politica.validar("minha" + MATRICULA + "!", null, null)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"minha senha e fulano", "sou o SILVA de tucurui", "Fulano-e-Silva"})
    void fulanoPontoSilvaRecusaCadaPedacoDoNome(String senha) {
        assertThatThrownBy(() -> politica.validar(senha, null, "fulano.silva@ifpa.edu.br"))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("partes do seu e-mail");
    }

    @Test
    void fulanoPontoSilvaAceitaSenhaSemOsPedacos() {
        assertThatCode(() -> politica.validar("cavalo correto bateria", null, "fulano.silva@ifpa.edu.br"))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"senha-do-dg-em-2026", "DG DG DG DG DG", "dgdgdgdgdgdg"})
    void parteLocalCurtaNaoRestringeNada(String senha) {
        assertThatCode(() -> politica.validar(senha, null, "dg@ifpa.edu.br")).doesNotThrowAnyException();
    }

    @Test
    void tiPontoTucuruiRecusaSoOPedacoLongo() {
        assertThatThrownBy(() -> politica.validar("campus TUCURUI do ifpa", null, "ti.tucurui@ifpa.edu.br"))
                .isInstanceOf(SenhaInvalida.class).hasMessageContaining("\"tucurui\"");
        assertThatCode(() -> politica.validar("setor de ti do campus", null, "ti.tucurui@ifpa.edu.br"))
                .doesNotThrowAnyException();
    }

    @Test
    void separadoresSaoPontoSublinhadoEHifen() {
        String email = "maria_jose-souza.lima@ifpa.edu.br";
        for (String pedaco : new String[]{"maria", "jose", "souza", "lima"}) {
            assertThatThrownBy(() -> politica.validar("senha com " + pedaco + " dentro", null, email))
                    .as(pedaco).isInstanceOf(SenhaInvalida.class);
        }
    }

    @Test
    void dominioDoEmailNaoEntraNaRegra() {
        assertThatCode(() -> politica.validar("gosto-do-ifpa.edu.br", null, "fulano.silva@ifpa.edu.br"))
                .doesNotThrowAnyException();
    }
}
