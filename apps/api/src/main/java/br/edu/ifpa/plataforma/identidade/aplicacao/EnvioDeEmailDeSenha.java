package br.edu.ifpa.plataforma.identidade.aplicacao;

import java.net.URI;

/** E-mails da recuperação e da alteração de senha. */
public interface EnvioDeEmailDeSenha {

    void enviarLinkDeRecuperacao(String destinatario, URI linkDeRecuperacao);

    /** Aviso de que a senha foi trocada, sem link. */
    void avisarSenhaAlterada(String destinatario);
}
