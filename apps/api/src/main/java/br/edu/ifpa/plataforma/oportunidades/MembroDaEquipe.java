package br.edu.ifpa.plataforma.oportunidades;

import java.time.Instant;
import java.util.UUID;

/**
 * Participante visto pelos outros participantes (RN-15), com o contato institucional.
 *
 * @param nomeExibicao nulo se ainda não criou o perfil
 * @param email nulo se a conta deixou de estar ativa
 */
public record MembroDaEquipe(UUID usuarioId, String nomeExibicao, PapelNaEquipe papel, String email,
                             Instant entrouEm) {
}
