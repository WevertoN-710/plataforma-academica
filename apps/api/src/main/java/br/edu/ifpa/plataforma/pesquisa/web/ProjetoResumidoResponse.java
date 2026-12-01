package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.Projetos;
import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Cartão da lista de projetos. */
record ProjetoResumidoResponse(UUID id, String titulo, Modalidade modalidade, String area, int vagas,
                               int vagasRestantes, boolean aceitaSolicitacoes, LocalDate inscricoesAte,
                               Instant criadoEm, List<CompetenciaResponse> competencias) {

    static ProjetoResumidoResponse de(Projetos.Resumido resumido) {
        ResumoDaOportunidade oportunidade = resumido.oportunidade();
        return new ProjetoResumidoResponse(oportunidade.id(), oportunidade.titulo(),
                resumido.projeto().getModalidade(), resumido.projeto().getArea(), oportunidade.vagas(),
                oportunidade.vagasRestantes(), oportunidade.aceitaSolicitacoes(), oportunidade.inscricoesAte(),
                oportunidade.criadoEm(), CompetenciaResponse.de(oportunidade.competencias()));
    }
}
