package br.edu.ifpa.plataforma.oportunidades;

/**
 * O pedido esbarrou no estado atual (409): solicitação duplicada, já respondida, sem vaga
 * ou alterada ao mesmo tempo por outra pessoa. A mensagem vai para a pessoa.
 */
public class ConflitoNaOportunidade extends RuntimeException {

    public ConflitoNaOportunidade(String mensagem) {
        super(mensagem);
    }
}
