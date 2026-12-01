package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.SolicitacaoDoUsuario;
import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;

import java.time.Instant;
import java.util.UUID;

/** Uma solicitação vista por quem a fez. */
record SolicitacaoResponse(UUID id, StatusSolicitacao status, String mensagem, Instant criadaEm,
                           Instant respondidaEm) {

    static SolicitacaoResponse de(SolicitacaoDoUsuario solicitacao) {
        return new SolicitacaoResponse(solicitacao.id(), solicitacao.status(), solicitacao.mensagem(),
                solicitacao.criadaEm(), solicitacao.respondidaEm());
    }
}
