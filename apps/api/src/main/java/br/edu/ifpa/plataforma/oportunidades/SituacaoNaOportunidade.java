package br.edu.ifpa.plataforma.oportunidades;

/**
 * Relação de uma pessoa com uma oportunidade.
 *
 * @param papel nulo se não participa
 * @param ultimaSolicitacao a mais recente, de qualquer situação; nula se nunca solicitou
 */
public record SituacaoNaOportunidade(PapelNaEquipe papel, SolicitacaoDoUsuario ultimaSolicitacao) {
}
