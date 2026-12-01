package br.edu.ifpa.plataforma.perfil.aplicacao;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import br.edu.ifpa.plataforma.perfil.dominio.Perfil;

import java.util.List;

/**
 * Perfil com o curso e as competências já resolvidos na taxonomia.
 *
 * @param curso        nulo para servidor
 * @param competencias ordenadas por área e nome
 */
public record PerfilDetalhado(Perfil perfil, Curso curso, List<Competencia> competencias) {
}
