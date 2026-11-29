package br.edu.ifpa.plataforma.identidade.aplicacao;

/** Token inexistente, expirado ou já usado: os casos não são distinguidos para quem chama. */
public class RecuperacaoInvalida extends RuntimeException {

    public RecuperacaoInvalida() {
        super("Link de recuperação inválido ou expirado");
    }
}
