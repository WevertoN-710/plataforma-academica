package br.edu.ifpa.plataforma.oportunidades;

import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Oportunidade vista de fora do módulo.
 *
 * @param vagasRestantes vagas menos os membros aceitos (o autor não ocupa vaga)
 * @param aceitaSolicitacoes aberta e dentro do prazo de inscrição
 */
public record ResumoDaOportunidade(UUID id, TipoOportunidade tipo, UUID autorId, String titulo, String descricao,
                                   StatusOportunidade status, int vagas, int vagasRestantes, LocalDate inscricoesAte,
                                   Instant criadoEm, boolean aceitaSolicitacoes,
                                   List<CompetenciaDaTaxonomia> competencias) {
}
