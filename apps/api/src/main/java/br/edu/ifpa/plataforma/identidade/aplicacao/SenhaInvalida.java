package br.edu.ifpa.plataforma.identidade.aplicacao;

/** A mensagem diz qual regra falhou e pode ser mostrada ao usuário. */
public class SenhaInvalida extends RuntimeException {

    public SenhaInvalida(String motivo) {
        super(motivo);
    }
}
