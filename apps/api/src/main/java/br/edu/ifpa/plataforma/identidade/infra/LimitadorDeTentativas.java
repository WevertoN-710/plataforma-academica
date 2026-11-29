package br.edu.ifpa.plataforma.identidade.infra;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Contador por janela fixa, em memória. Vale para uma única instância da API
 * e zera quando a aplicação reinicia.
 */
@Component
public class LimitadorDeTentativas {

    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();
    private final Clock clock;

    LimitadorDeTentativas(Clock clock) {
        this.clock = clock;
    }

    /** Registra uma tentativa e diz se ela ainda está dentro do limite. */
    public boolean tentar(String chave, int limite, Duration duracao) {
        Instant agora = clock.instant();
        if (janelas.size() > LIMPAR_ACIMA_DE) {
            janelas.values().removeIf(janela -> janela.encerrada(agora));
        }
        Janela janela = janelas.compute(chave, (k, atual) ->
                atual == null || atual.encerrada(agora)
                        ? new Janela(agora.plus(duracao), 1)
                        : new Janela(atual.fim(), atual.tentativas() + 1));
        return janela.tentativas() <= limite;
    }

    private record Janela(Instant fim, int tentativas) {
        boolean encerrada(Instant agora) {
            return !agora.isBefore(fim);
        }
    }
}
