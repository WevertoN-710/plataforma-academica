package br.edu.ifpa.plataforma.identidade.aplicacao;

public class LimiteDeTentativasExcedido extends RuntimeException {

    public LimiteDeTentativasExcedido() {
        super("Limite de tentativas excedido");
    }
}
