package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Apaga, a cada hora, os cadastros pendentes cujo link já expirou. */
@Service
public class LimpezaDeCadastrosExpirados {

    private static final Logger log = LoggerFactory.getLogger(LimpezaDeCadastrosExpirados.class);

    private final CadastroPendenteRepository pendentes;
    private final Clock clock;

    LimpezaDeCadastrosExpirados(CadastroPendenteRepository pendentes, Clock clock) {
        this.pendentes = pendentes;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void executar() {
        int removidos = pendentes.removerExpirados(clock.instant());
        if (removidos > 0) {
            log.info("Cadastros pendentes expirados removidos: {}", removidos);
        }
    }
}
