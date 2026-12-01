package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.aplicacao.PerfilDetalhado;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** O próprio perfil, com tudo o que a pessoa pode editar. Sem matrícula nem e-mail. */
record MeuPerfilResponse(UUID usuarioId, String nomeExibicao, CursoResponse curso, String periodo,
                         String apresentacao, List<CompetenciaResponse> competencias, Instant atualizadoEm) {

    static MeuPerfilResponse de(PerfilDetalhado detalhado) {
        var perfil = detalhado.perfil();
        return new MeuPerfilResponse(perfil.getUsuarioId(), perfil.getNomeExibicao(),
                CursoResponse.de(detalhado.curso()), perfil.getPeriodo(), perfil.getApresentacao(),
                CompetenciaResponse.de(detalhado.competencias()), perfil.getAtualizadoEm());
    }
}
