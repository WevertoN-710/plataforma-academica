package br.edu.ifpa.plataforma.oportunidades;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * O que se informa para publicar. Os textos são conferidos na publicação.
 *
 * @param inscricoesAte último dia para solicitar; nulo: sem prazo
 */
public record NovaOportunidade(TipoOportunidade tipo, UUID autorId, String titulo, String descricao,
                               Integer vagas, LocalDate inscricoesAte, List<UUID> competencias) {
}
