package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;

import java.util.List;
import java.util.UUID;

record CompetenciaResponse(UUID id, String nome, String area) {

    static List<CompetenciaResponse> de(List<Competencia> competencias) {
        return competencias.stream()
                .map(competencia -> new CompetenciaResponse(competencia.getId(), competencia.getNome(),
                        competencia.getArea()))
                .toList();
    }
}
