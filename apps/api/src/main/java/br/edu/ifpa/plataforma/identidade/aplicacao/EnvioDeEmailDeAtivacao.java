package br.edu.ifpa.plataforma.identidade.aplicacao;

import java.net.URI;

public interface EnvioDeEmailDeAtivacao {

    void enviar(String destinatario, URI linkDeAtivacao);
}
