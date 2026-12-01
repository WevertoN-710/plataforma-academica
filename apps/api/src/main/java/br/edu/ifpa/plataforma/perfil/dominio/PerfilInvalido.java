package br.edu.ifpa.plataforma.perfil.dominio;

/** Dados do perfil fora das regras. A mensagem diz qual regra falhou e pode ser mostrada ao usuário. */
public class PerfilInvalido extends RuntimeException {

    public PerfilInvalido(String motivo) {
        super(motivo);
    }
}
