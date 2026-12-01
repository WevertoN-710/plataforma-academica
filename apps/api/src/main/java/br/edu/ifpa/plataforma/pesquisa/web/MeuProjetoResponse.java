package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.StatusOportunidade;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.Projetos;
import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;

import java.time.Instant;
import java.util.UUID;

/** Projeto publicado por quem pediu, com o número de solicitações pendentes. */
record MeuProjetoResponse(UUID id, String titulo, Modalidade modalidade, String area, StatusOportunidade status,
                          int vagas, int vagasRestantes, boolean aceitaSolicitacoes, long pendentes,
                          Instant criadoEm) {

    static MeuProjetoResponse de(Projetos.DoAutor doAutor) {
        ResumoDaOportunidade oportunidade = doAutor.publicado().oportunidade();
        return new MeuProjetoResponse(oportunidade.id(), oportunidade.titulo(), doAutor.projeto().getModalidade(),
                doAutor.projeto().getArea(), oportunidade.status(), oportunidade.vagas(),
                oportunidade.vagasRestantes(), oportunidade.aceitaSolicitacoes(), doAutor.publicado().pendentes(),
                oportunidade.criadoEm());
    }
}
