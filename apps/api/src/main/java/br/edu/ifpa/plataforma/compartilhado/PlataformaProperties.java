package br.edu.ifpa.plataforma.compartilhado;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

/**
 * @param urlBaseWeb     endereço público do frontend, usado nos links enviados por e-mail
 *                       (nunca derivado do cabeçalho Host — RNF-SEG-22)
 * @param emailRemetente remetente dos e-mails enviados pela plataforma
 */
@Validated
@ConfigurationProperties("plataforma")
public record PlataformaProperties(
        @NotNull URI urlBaseWeb,
        @NotBlank String emailRemetente) {
}
