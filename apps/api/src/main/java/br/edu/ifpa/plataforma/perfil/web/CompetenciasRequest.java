package br.edu.ifpa.plataforma.perfil.web;

import java.util.List;
import java.util.UUID;

/** A lista completa de competências escolhidas; substitui a atual. */
record CompetenciasRequest(List<UUID> competencias) {
}
