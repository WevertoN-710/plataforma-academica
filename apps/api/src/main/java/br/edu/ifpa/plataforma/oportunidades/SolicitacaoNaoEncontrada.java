package br.edu.ifpa.plataforma.oportunidades;

/** A solicitação não existe ou quem pediu não pode agir sobre ela: 404, nunca 403. */
public class SolicitacaoNaoEncontrada extends RuntimeException {

    public SolicitacaoNaoEncontrada() {
        super("Solicitação não encontrada");
    }
}
