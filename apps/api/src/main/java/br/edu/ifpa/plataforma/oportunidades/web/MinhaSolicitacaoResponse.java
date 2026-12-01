package br.edu.ifpa.plataforma.oportunidades.web;

import br.edu.ifpa.plataforma.oportunidades.SolicitacaoDoUsuario;
import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;

import java.time.Instant;
import java.util.UUID;

record MinhaSolicitacaoResponse(UUID id, OportunidadeResponse oportunidade, StatusSolicitacao status,
                                String mensagem, Instant criadaEm, Instant respondidaEm) {

    record OportunidadeResponse(UUID id, String titulo) {
    }

    static MinhaSolicitacaoResponse de(SolicitacaoDoUsuario solicitacao) {
        return new MinhaSolicitacaoResponse(solicitacao.id(),
                new OportunidadeResponse(solicitacao.oportunidadeId(), solicitacao.tituloDaOportunidade()),
                solicitacao.status(), solicitacao.mensagem(), solicitacao.criadaEm(), solicitacao.respondidaEm());
    }
}
