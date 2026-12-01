package br.edu.ifpa.plataforma.oportunidades;

import java.time.Instant;
import java.util.UUID;

/** Uma solicitação vista por quem a fez. */
public record SolicitacaoDoUsuario(UUID id, UUID oportunidadeId, String tituloDaOportunidade,
                                   StatusSolicitacao status, String mensagem, Instant criadaEm,
                                   Instant respondidaEm) {
}
