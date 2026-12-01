package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.SolicitacaoRecebida;
import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Solicitação vista pelo autor: o perfil de quem pediu, sem matrícula nem e-mail. */
record SolicitacaoRecebidaResponse(UUID id, StatusSolicitacao status, String mensagem, Instant criadaEm,
                                   Instant respondidaEm, SolicitanteResponse solicitante) {

    /** @param nomeExibicao nulo se ainda não criou o perfil */
    record SolicitanteResponse(UUID usuarioId, String nomeExibicao, String curso,
                               List<CompetenciaResponse> competencias) {
    }

    static SolicitacaoRecebidaResponse de(SolicitacaoRecebida recebida) {
        return new SolicitacaoRecebidaResponse(recebida.id(), recebida.status(), recebida.mensagem(),
                recebida.criadaEm(), recebida.respondidaEm(),
                new SolicitanteResponse(recebida.solicitanteId(), recebida.nomeExibicao(), recebida.curso(),
                        CompetenciaResponse.de(recebida.competencias())));
    }
}
