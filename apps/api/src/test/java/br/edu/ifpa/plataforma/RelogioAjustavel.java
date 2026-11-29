package br.edu.ifpa.plataforma;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/** Relógio real, deslocado pelo quanto o teste mandar avançar. */
public class RelogioAjustavel extends Clock {

    private final AtomicReference<Duration> deslocamento = new AtomicReference<>(Duration.ZERO);

    public void avancar(Duration duracao) {
        deslocamento.accumulateAndGet(duracao, Duration::plus);
    }

    public void reiniciar() {
        deslocamento.set(Duration.ZERO);
    }

    @Override
    public Instant instant() {
        return Instant.now().plus(deslocamento.get());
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
