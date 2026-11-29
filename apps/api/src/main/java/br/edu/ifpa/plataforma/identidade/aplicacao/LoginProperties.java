package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param falhasPorIdentificador falhas dentro da janela que bloqueiam um identificador,
 *                               exista ou não a conta
 * @param falhasPorIp            falhas dentro da janela que bloqueiam um IP
 * @param janela                 período em que as falhas são contadas
 * @param bloqueioInicial        duração do primeiro bloqueio do identificador; dobra a cada
 *                               falha seguinte
 * @param bloqueioMaximo         teto da duração do bloqueio do identificador
 */
@ConfigurationProperties("plataforma.identidade.login")
public record LoginProperties(
        @DefaultValue("5") int falhasPorIdentificador,
        @DefaultValue("20") int falhasPorIp,
        @DefaultValue("15m") Duration janela,
        @DefaultValue("1m") Duration bloqueioInicial,
        @DefaultValue("15m") Duration bloqueioMaximo) {
}
