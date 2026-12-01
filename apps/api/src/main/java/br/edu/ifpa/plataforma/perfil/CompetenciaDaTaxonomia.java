package br.edu.ifpa.plataforma.perfil;

import java.util.UUID;

/** Item da taxonomia de competências, visto de fora do módulo. */
public record CompetenciaDaTaxonomia(UUID id, String nome, String area) {
}
