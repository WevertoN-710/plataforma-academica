package br.edu.ifpa.plataforma.oportunidades;

/**
 * A oportunidade não existe ou não é visível para quem pediu. As duas situações têm a
 * mesma resposta (404): quem não pode ver não descobre que ela existe.
 */
public class OportunidadeNaoEncontrada extends RuntimeException {

    public OportunidadeNaoEncontrada() {
        super("Oportunidade não encontrada");
    }
}
