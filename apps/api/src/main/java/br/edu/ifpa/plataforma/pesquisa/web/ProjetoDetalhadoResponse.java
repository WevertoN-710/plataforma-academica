package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe;
import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.StatusOportunidade;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.Projetos;
import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Detalhe do projeto visto por quem pediu.
 *
 * @param meuPapel         nulo se não participa
 * @param minhaSolicitacao a mais recente; nula se nunca solicitou
 */
record ProjetoDetalhadoResponse(UUID id, String titulo, String descricao, Modalidade modalidade, String area,
                                String orientadorNome, StatusOportunidade status, int vagas, int vagasRestantes,
                                LocalDate inscricoesAte, boolean aceitaSolicitacoes, Instant criadoEm,
                                AutorResponse autor, List<CompetenciaResponse> competencias,
                                List<CompetenciaResponse> competenciasEmComum, PapelNaEquipe meuPapel,
                                SolicitacaoResponse minhaSolicitacao) {

    /** @param nomeExibicao nulo se o autor ainda não criou o perfil */
    record AutorResponse(UUID usuarioId, String nomeExibicao) {
    }

    static ProjetoDetalhadoResponse de(Projetos.Detalhado detalhado) {
        ResumoDaOportunidade oportunidade = detalhado.oportunidade();
        var projeto = detalhado.projeto();
        var situacao = detalhado.situacao();
        return new ProjetoDetalhadoResponse(oportunidade.id(), oportunidade.titulo(), oportunidade.descricao(),
                projeto.getModalidade(), projeto.getArea(), projeto.getOrientadorNome(), oportunidade.status(),
                oportunidade.vagas(), oportunidade.vagasRestantes(), oportunidade.inscricoesAte(),
                oportunidade.aceitaSolicitacoes(), oportunidade.criadoEm(),
                new AutorResponse(oportunidade.autorId(), detalhado.nomeDoAutor()),
                CompetenciaResponse.de(oportunidade.competencias()),
                CompetenciaResponse.de(detalhado.competenciasEmComum()), situacao.papel(),
                situacao.ultimaSolicitacao() == null ? null : SolicitacaoResponse.de(situacao.ultimaSolicitacao()));
    }
}
