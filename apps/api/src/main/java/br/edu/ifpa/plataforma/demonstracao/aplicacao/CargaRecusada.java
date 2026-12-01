package br.edu.ifpa.plataforma.demonstracao.aplicacao;

/** A carga de demonstração não roda neste ambiente ou neste banco. Nada foi gravado. */
public class CargaRecusada extends IllegalStateException {

    public CargaRecusada(String mensagem) {
        super(mensagem);
    }
}
