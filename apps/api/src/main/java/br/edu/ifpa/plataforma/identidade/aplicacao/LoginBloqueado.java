package br.edu.ifpa.plataforma.identidade.aplicacao;

import java.time.Duration;

/** Limite de tentativas atingido, por identificador ou por IP. */
public class LoginBloqueado extends RuntimeException {

    private final Duration espera;

    public LoginBloqueado(Duration espera) {
        super("Limite de tentativas de login atingido");
        this.espera = espera;
    }

    public Duration espera() {
        return espera;
    }
}
