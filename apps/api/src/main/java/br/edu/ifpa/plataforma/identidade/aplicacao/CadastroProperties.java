package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.regex.Pattern;

/**
 * @param limitePorMatricula pedidos de aluno por matrícula, dentro da janela
 * @param limitePorEmail     pedidos de servidor por e-mail, dentro da janela
 * @param limitePorIp        pedidos por IP dentro da janela, contados à parte para aluno
 *                           e para servidor
 * @param formatoMatricula   expressão regular da matrícula aceita no cadastro. Validada
 *                           na subida: uma expressão inválida impede a aplicação de iniciar.
 *                           Os 4 primeiros caracteres são sempre conferidos como ano de
 *                           ingresso, qualquer que seja a expressão.
 * @param dominioServidor    único domínio aceito no e-mail de servidor; subdomínios são recusados
 */
@ConfigurationProperties("plataforma.identidade.cadastro")
public record CadastroProperties(
        @DefaultValue("3") int limitePorMatricula,
        @DefaultValue("3") int limitePorEmail,
        @DefaultValue("10") int limitePorIp,
        @DefaultValue("1h") Duration janelaDoLimite,
        @DefaultValue("^[0-9]{11,12}$") String formatoMatricula,
        @DefaultValue("ifpa.edu.br") String dominioServidor) {

    public CadastroProperties {
        Pattern.compile(formatoMatricula);
        if (dominioServidor == null || dominioServidor.isBlank()) {
            throw new IllegalArgumentException("plataforma.identidade.cadastro.dominio-servidor não pode ser vazio");
        }
    }

    public Pattern padraoDaMatricula() {
        return Pattern.compile(formatoMatricula);
    }
}
