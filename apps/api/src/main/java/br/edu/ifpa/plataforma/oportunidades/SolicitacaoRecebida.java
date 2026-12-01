package br.edu.ifpa.plataforma.oportunidades;

import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Solicitação vista pelo autor da oportunidade: nome, curso e competências do perfil de
 * quem pediu. Nunca matrícula nem e-mail.
 *
 * @param nomeExibicao nulo se o solicitante ainda não criou o perfil
 */
public record SolicitacaoRecebida(UUID id, StatusSolicitacao status, String mensagem, Instant criadaEm,
                                  Instant respondidaEm, UUID solicitanteId, String nomeExibicao, String curso,
                                  List<CompetenciaDaTaxonomia> competencias) {
}
