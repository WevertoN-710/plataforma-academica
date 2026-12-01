package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;

import java.util.List;
import java.util.UUID;

record CompetenciaResponse(UUID id, String nome, String area) {

    static List<CompetenciaResponse> de(List<CompetenciaDaTaxonomia> competencias) {
        return competencias.stream()
                .map(competencia -> new CompetenciaResponse(competencia.id(), competencia.nome(), competencia.area()))
                .toList();
    }
}
