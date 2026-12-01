package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.MembroDaEquipe;
import br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe;

import java.util.UUID;

/** Participante com o e-mail institucional, visto só pelos outros participantes (RN-15). */
record MembroResponse(UUID usuarioId, String nomeExibicao, PapelNaEquipe papel, String email) {

    static MembroResponse de(MembroDaEquipe membro) {
        return new MembroResponse(membro.usuarioId(), membro.nomeExibicao(), membro.papel(), membro.email());
    }
}
