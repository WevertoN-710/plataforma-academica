package br.edu.ifpa.plataforma.oportunidades;

/** Dados fora das regras ou pedido que as regras não permitem (422). A mensagem vai para a pessoa. */
public class OportunidadeInvalida extends RuntimeException {

    public OportunidadeInvalida(String mensagem) {
        super(mensagem);
    }
}
