package br.edu.ifpa.plataforma.identidade.aplicacao;

/** Na alteração estando logado: a senha atual informada não confere. */
public class SenhaAtualIncorreta extends RuntimeException {

    public SenhaAtualIncorreta() {
        super("Senha atual incorreta");
    }
}
