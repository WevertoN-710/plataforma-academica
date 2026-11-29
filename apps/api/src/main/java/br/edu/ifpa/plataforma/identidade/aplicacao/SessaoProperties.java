package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param inatividade        tempo sem uso que encerra a sessão
 * @param inatividadeElevada o mesmo, para quem tem papel de coordenação ou administração
 * @param duracaoMaxima      tempo desde o login que encerra a sessão, mesmo em uso
 */
@ConfigurationProperties("plataforma.identidade.sessao")
public record SessaoProperties(
        @DefaultValue("60m") Duration inatividade,
        @DefaultValue("15m") Duration inatividadeElevada,
        @DefaultValue("12h") Duration duracaoMaxima) {
}
