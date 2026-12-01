package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

/** Resposta da busca na taxonomia: as competências encontradas, agrupadas por área. */
record AreaDeCompetenciasResponse(String area, List<ItemDaArea> competencias) {

    record ItemDaArea(UUID id, String nome) {
    }

    // A lista chega ordenada por área; a ordem é mantida.
    static List<AreaDeCompetenciasResponse> agrupar(List<Competencia> competencias) {
        var porArea = new LinkedHashMap<String, List<ItemDaArea>>();
        for (Competencia competencia : competencias) {
            porArea.computeIfAbsent(competencia.getArea(), area -> new ArrayList<>())
                    .add(new ItemDaArea(competencia.getId(), competencia.getNome()));
        }
        return porArea.entrySet().stream()
                .map(entrada -> new AreaDeCompetenciasResponse(entrada.getKey(), List.copyOf(entrada.getValue())))
                .toList();
    }
}
