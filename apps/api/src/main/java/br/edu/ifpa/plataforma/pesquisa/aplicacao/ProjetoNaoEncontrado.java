package br.edu.ifpa.plataforma.pesquisa.aplicacao;

/** O projeto não existe (404). */
public class ProjetoNaoEncontrado extends RuntimeException {

    public ProjetoNaoEncontrado() {
        super("Projeto não encontrado");
    }
}
