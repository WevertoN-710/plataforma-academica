package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Limites do pedido de recuperação de senha, com os mesmos valores do cadastro.
 *
 * @param limitePorIdentificador pedidos por conta dentro da janela; a matrícula e o e-mail
 *                               do mesmo aluno contam juntos. Acima dele, a resposta não muda
 *                               e nenhum e-mail é enviado
 * @param limitePorIp            pedidos por IP dentro da janela; acima dele, 429
 * @param janelaDoLimite         período em que os pedidos são contados
 */
@ConfigurationProperties("plataforma.identidade.recuperacao")
public record RecuperacaoProperties(
        @DefaultValue("3") int limitePorIdentificador,
        @DefaultValue("10") int limitePorIp,
        @DefaultValue("1h") Duration janelaDoLimite) {
}
