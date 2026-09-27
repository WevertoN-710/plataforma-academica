package br.edu.ifpa.plataforma.identidade.aplicacao;

/** Token inexistente, expirado ou já usado: os casos não são distinguidos para quem chama. */
public class AtivacaoInvalida extends RuntimeException {

    public AtivacaoInvalida() {
        super("Link de ativação inválido ou expirado");
    }
}
