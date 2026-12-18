package br.edu.ifpa.plataforma.perfil;

import java.util.List;
import java.util.UUID;

/**
 * Perfil visto de fora do módulo: o mesmo que o perfil público mostra, sem período.
 *
 * @param curso nome do curso para a tela, com o nível quando técnico; nulo para servidor
 */
public record ResumoDoPerfil(UUID usuarioId, String nomeExibicao, String curso,
                             List<CompetenciaDaTaxonomia> competencias) {
}
