package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import br.edu.ifpa.plataforma.perfil.dominio.NivelCurso;

import java.util.UUID;

/** @param nomeExibicao o nome com o nível, quando técnico; é o que a tela mostra */
record CursoResponse(UUID id, String nome, NivelCurso nivel, String nomeExibicao) {

    static CursoResponse de(Curso curso) {
        return curso == null ? null : new CursoResponse(curso.getId(), curso.getNome(), curso.getNivel(),
                curso.nomeParaExibicao());
    }
}
