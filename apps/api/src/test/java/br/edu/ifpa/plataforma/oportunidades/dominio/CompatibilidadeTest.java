package br.edu.ifpa.plataforma.oportunidades.dominio;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CompatibilidadeTest {

    @Test
    void jaccardEmPercentualInteiro() {
        assertThat(Compatibilidade.percentual(2, 3, 4)).isEqualTo(40);  // {A,B,C} e {A,C,D,E}
        assertThat(Compatibilidade.percentual(2, 2, 2)).isEqualTo(100);
        assertThat(Compatibilidade.percentual(1, 2, 2)).isEqualTo(33); // 1/3
        assertThat(Compatibilidade.percentual(2, 3, 2)).isEqualTo(67); // 2/3
        assertThat(Compatibilidade.percentual(1, 1, 1)).isEqualTo(100);
        assertThat(Compatibilidade.percentual(0, 3, 4)).isZero();
        assertThat(Compatibilidade.percentual(0, 0, 0)).isZero();
    }
}
