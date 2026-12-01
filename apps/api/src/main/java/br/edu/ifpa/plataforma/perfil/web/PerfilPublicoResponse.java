package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.aplicacao.PerfilDetalhado;

import java.util.List;
import java.util.UUID;

/**
 * Perfil visto por outra pessoa: nome, curso, apresentação e competências, nada mais.
 * Nunca matrícula nem e-mail (RNF-SEG-37).
 */
record PerfilPublicoResponse(UUID usuarioId, String nomeExibicao, CursoResponse curso, String apresentacao,
                             List<CompetenciaResponse> competencias) {

    static PerfilPublicoResponse de(PerfilDetalhado detalhado) {
        var perfil = detalhado.perfil();
        return new PerfilPublicoResponse(perfil.getUsuarioId(), perfil.getNomeExibicao(),
                CursoResponse.de(detalhado.curso()), perfil.getApresentacao(),
                CompetenciaResponse.de(detalhado.competencias()));
    }
}
