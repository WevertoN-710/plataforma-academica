package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.aplicacao.LoginProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite de tentativas de login (RNF-SEG-05), por identificador e por IP. Em memória: vale
 * para uma única instância da API e zera quando a aplicação reinicia.
 *
 * <p>Cada tentativa é contada como falha <em>antes</em> de a senha ser conferida e
 * devolvida se der certo. Contar só depois deixaria passar qualquer número de tentativas
 * simultâneas, todas conferidas antes da primeira falha.
 */
@Component
public class LimitadorDeLogin {

    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final Map<String, Identificador> porIdentificador = new ConcurrentHashMap<>();
    private final Map<String, List<Instant>> porIp = new ConcurrentHashMap<>();
    private final LoginProperties config;
    private final Clock clock;

    public LimitadorDeLogin(LoginProperties config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    /** Vazio se a tentativa pode seguir; senão, quanto falta para a próxima ser aceita. */
    public Optional<Duration> reservar(String identificador, String ip) {
        Instant agora = clock.instant();
        limpar(agora);

        Optional<Duration> esperaDoIp = reservarIp(ip, agora);
        if (esperaDoIp.isPresent()) {
            return esperaDoIp;
        }
        Optional<Duration> esperaDoIdentificador = reservarIdentificador(chave(identificador), agora);
        if (esperaDoIdentificador.isPresent()) {
            devolverIp(ip);
        }
        return esperaDoIdentificador;
    }

    /** A senha estava certa: zera o identificador e devolve a tentativa do IP. */
    public void confirmarSucesso(String identificador, String ip) {
        porIdentificador.remove(chave(identificador));
        devolverIp(ip);
    }

    /**
     * O dono da conta provou a posse do e-mail na recuperação de senha: zera as falhas e o
     * bloqueio do identificador (ADR 0026). O contador por IP não muda, para que a
     * recuperação não sirva para limpar a origem de quem estava errando.
     */
    public void liberarIdentificador(String identificador) {
        porIdentificador.remove(chave(identificador));
    }

    // As demais falhas do IP continuam contando: entrar na própria conta não pode zerar as
    // tentativas feitas contra as contas dos outros.
    private void devolverIp(String ip) {
        porIp.computeIfPresent(ip, (k, falhas) -> {
            var restantes = falhas.subList(0, falhas.size() - 1);
            return restantes.isEmpty() ? null : List.copyOf(restantes);
        });
    }

    private Optional<Duration> reservarIp(String ip, Instant agora) {
        var espera = new Espera();
        porIp.compute(ip, (k, atuais) -> {
            List<Instant> falhas = recentes(atuais, agora);
            if (falhas.size() >= config.falhasPorIp()) {
                Instant libera = falhas.get(falhas.size() - config.falhasPorIp()).plus(config.janela());
                espera.valor = Duration.between(agora, libera);
            } else {
                falhas.add(agora);
            }
            return List.copyOf(falhas);
        });
        return Optional.ofNullable(espera.valor);
    }

    private Optional<Duration> reservarIdentificador(String chave, Instant agora) {
        var espera = new Espera();
        porIdentificador.compute(chave, (k, atual) -> {
            if (atual != null && agora.isBefore(atual.bloqueadoAte())) {
                espera.valor = Duration.between(agora, atual.bloqueadoAte());
                return atual;
            }
            List<Instant> falhas = recentes(atual == null ? null : atual.falhas(), agora);
            falhas.add(agora);

            // Depois do primeiro bloqueio, cada falha bloqueia de novo, por mais tempo, até
            // passar uma janela inteira sem tentativas.
            boolean reincidente = atual != null && atual.bloqueios() > 0
                    && agora.isBefore(atual.bloqueadoAte().plus(config.janela()));
            int bloqueios = reincidente ? atual.bloqueios() + 1
                    : falhas.size() >= config.falhasPorIdentificador() ? 1 : 0;
            Instant bloqueadoAte = bloqueios == 0 ? Instant.EPOCH : agora.plus(duracaoDoBloqueio(bloqueios));
            return new Identificador(List.copyOf(falhas), bloqueios, bloqueadoAte);
        });
        return Optional.ofNullable(espera.valor);
    }

    // Dobra a cada bloqueio seguido, até o máximo.
    private Duration duracaoDoBloqueio(int bloqueios) {
        Duration duracao = config.bloqueioInicial().multipliedBy(1L << Math.min(bloqueios - 1, 20));
        return duracao.compareTo(config.bloqueioMaximo()) > 0 ? config.bloqueioMaximo() : duracao;
    }

    private List<Instant> recentes(List<Instant> falhas, Instant agora) {
        var recentes = new ArrayList<Instant>();
        if (falhas != null) {
            Instant inicio = agora.minus(config.janela());
            falhas.stream().filter(falha -> falha.isAfter(inicio)).forEach(recentes::add);
        }
        return recentes;
    }

    private void limpar(Instant agora) {
        if (porIp.size() > LIMPAR_ACIMA_DE) {
            porIp.values().removeIf(falhas -> recentes(falhas, agora).isEmpty());
        }
        if (porIdentificador.size() > LIMPAR_ACIMA_DE) {
            porIdentificador.values().removeIf(estado -> recentes(estado.falhas(), agora).isEmpty()
                    && !agora.isBefore(estado.bloqueadoAte().plus(config.janela())));
        }
    }

    // Tamanho fixo, qualquer que seja o texto digitado, e sem identificadores em memória.
    private static String chave(String identificador) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identificador.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private record Identificador(List<Instant> falhas, int bloqueios, Instant bloqueadoAte) {
    }

    private static final class Espera {
        private Duration valor;
    }
}
