package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.regex.Pattern;

/**
 * @param formatoMatricula expressão regular da matrícula aceita no cadastro. Validada
 *                         na subida: uma expressão inválida impede a aplicação de iniciar.
 *                         Os 4 primeiros caracteres são sempre conferidos como ano de
 *                         ingresso, qualquer que seja a expressão.
 */
@ConfigurationProperties("plataforma.identidade.cadastro")
public record CadastroProperties(
        @DefaultValue("3") int limitePorMatricula,
        @DefaultValue("10") int limitePorIp,
        @DefaultValue("1h") Duration janelaDoLimite,
        @DefaultValue("^[0-9]{11,12}$") String formatoMatricula) {

    public CadastroProperties {
        Pattern.compile(formatoMatricula);
    }

    public Pattern padraoDaMatricula() {
        return Pattern.compile(formatoMatricula);
    }
}
