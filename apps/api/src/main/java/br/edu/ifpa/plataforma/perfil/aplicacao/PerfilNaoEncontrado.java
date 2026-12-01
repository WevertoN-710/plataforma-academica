package br.edu.ifpa.plataforma.perfil.aplicacao;

/** O perfil não existe, ou a conta dona dele não está ativa. Sai como 404, sem dizer qual. */
public class PerfilNaoEncontrado extends RuntimeException {

    public PerfilNaoEncontrado() {
        super("Perfil não encontrado");
    }
}
