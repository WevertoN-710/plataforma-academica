package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.aplicacao.LoginProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LimitadorDeLoginTest {

    private static final Duration MINUTO = Duration.ofMinutes(1);

    private final RelogioFixo relogio = new RelogioFixo();
    private final LimitadorDeLogin limitador = new LimitadorDeLogin(
            new LoginProperties(5, 20, Duration.ofMinutes(15), MINUTO, Duration.ofMinutes(15)), relogio);

    @Test
    void bloqueioDobraACadaFalhaAteOMaximo() {
        falhas("a", 5);
        for (int minutos : new int[]{1, 2, 4, 8, 15, 15}) {
            Duration bloqueio = Duration.ofMinutes(minutos);
            assertThat(reservar("a")).contains(bloqueio);
            relogio.avancar(bloqueio.minusSeconds(1));
            assertThat(reservar("a")).contains(Duration.ofSeconds(1));
            relogio.avancar(Duration.ofSeconds(1));
            assertThat(reservar("a")).as("após %d min", minutos).isEmpty();
        }
    }

    @Test
    void tentativaBloqueadaNaoAumentaOBloqueio() {
        falhas("a", 5);
        for (int i = 0; i < 50; i++) {
            assertThat(reservar("a")).contains(MINUTO);
        }
    }

    @Test
    void falhasForaDaJanelaNaoContam() {
        falhas("a", 4);
        relogio.avancar(Duration.ofMinutes(15));

        falhas("a", 4);
    }

    @Test
    void janelaDeslizaComCadaFalha() {
        for (int i = 0; i < 4; i++) {
            falhas("a", 1);
            relogio.avancar(Duration.ofMinutes(4));
        }
        // Passados 16 min, a primeira saiu da janela: restam 3, e cabem mais duas.
        falhas("a", 2);
        assertThat(reservar("a")).contains(MINUTO);
    }

    @Test
    void umaJanelaSemTentativasRecomecaDoZero() {
        falhas("a", 5);
        relogio.avancar(MINUTO.plus(Duration.ofMinutes(15)));

        falhas("a", 5);
        assertThat(reservar("a")).contains(MINUTO);
    }

    @Test
    void sucessoZeraOIdentificador() {
        falhas("a", 4);
        assertThat(reservar("a")).isEmpty();
        limitador.confirmarSucesso("a", "ip");

        falhas("a", 5);
    }

    @Test
    void sucessoNaoApagaAsOutrasFalhasDoIp() {
        for (int i = 0; i < 19; i++) {
            falhas("alvo-" + i, 1);
        }
        assertThat(reservar("propria")).isEmpty();
        limitador.confirmarSucesso("propria", "ip");

        assertThat(reservar("outra")).isEmpty();
        assertThat(reservar("mais-uma")).contains(Duration.ofMinutes(15));
    }

    @Test
    void ipEhLiberadoQuandoAFalhaMaisAntigaSaiDaJanela() {
        falhas("primeira", 1);
        relogio.avancar(Duration.ofMinutes(10));
        for (int i = 0; i < 19; i++) {
            falhas("alvo-" + i, 1);
        }

        assertThat(reservar("outra")).contains(Duration.ofMinutes(5));
        relogio.avancar(Duration.ofMinutes(5));
        assertThat(reservar("outra")).isEmpty();
    }

    @Test
    void tentativaEmIdentificadorBloqueadoNaoContaParaOIp() {
        falhas("a", 5);
        for (int i = 0; i < 50; i++) {
            reservar("a");
        }

        assertThat(reservar("b")).isEmpty();
    }

    @Test
    void ipsDiferentesNaoSeMisturam() {
        for (int i = 0; i < 20; i++) {
            falhas("alvo-" + i, 1);
        }

        assertThat(limitador.reservar("outra", "outro-ip")).isEmpty();
    }

    private void falhas(String identificador, int vezes) {
        for (int i = 0; i < vezes; i++) {
            assertThat(reservar(identificador)).isEmpty();
        }
    }

    private Optional<Duration> reservar(String identificador) {
        return limitador.reservar(identificador, "ip");
    }

    private static final class RelogioFixo extends Clock {

        private Instant agora = Instant.parse("2026-01-01T00:00:00Z");

        void avancar(Duration duracao) {
            agora = agora.plus(duracao);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            throw new UnsupportedOperationException();
        }
    }
}
