package br.edu.ifpa.plataforma.identidade.aplicacao;

/** Senha errada, conta inexistente ou não ativa: os casos não são distinguidos para quem chama. */
public class CredencialIncorreta extends RuntimeException {

    public CredencialIncorreta() {
        super("Credencial incorreta");
    }
}
