package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import br.edu.ifpa.plataforma.oportunidades.infra.ParticipanteRepository;
import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;
import br.edu.ifpa.plataforma.perfil.Perfis;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Monta o resumo de várias oportunidades com duas consultas: competências e membros. */
@Component
class Resumos {

    private final ParticipanteRepository participantes;
    private final Perfis perfis;
    private final Clock relogio;

    Resumos(ParticipanteRepository participantes, Perfis perfis, Clock relogio) {
        this.participantes = participantes;
        this.perfis = perfis;
        this.relogio = relogio;
    }

    ResumoDaOportunidade de(Oportunidade oportunidade) {
        return de(List.of(oportunidade)).getFirst();
    }

    List<ResumoDaOportunidade> de(Collection<Oportunidade> oportunidades) {
        if (oportunidades.isEmpty()) {
            return List.of();
        }
        Set<UUID> ids = new HashSet<>();
        Set<UUID> idsDeCompetencias = new HashSet<>();
        for (Oportunidade oportunidade : oportunidades) {
            ids.add(oportunidade.getId());
            idsDeCompetencias.addAll(oportunidade.getCompetencias());
        }
        List<CompetenciaDaTaxonomia> taxonomia = perfis.competencias(idsDeCompetencias);
        Map<UUID, Long> membros = participantes.membrosPorOportunidade(ids).stream()
                .collect(Collectors.toMap(ParticipanteRepository.MembrosPorOportunidade::getOportunidadeId,
                        ParticipanteRepository.MembrosPorOportunidade::getMembros));
        var agora = relogio.instant();

        return oportunidades.stream().map(oportunidade -> {
            Set<UUID> exigidas = oportunidade.getCompetencias();
            int restantes = (int) Math.max(0, oportunidade.getVagas() - membros.getOrDefault(oportunidade.getId(), 0L));
            return new ResumoDaOportunidade(oportunidade.getId(), oportunidade.getTipo(), oportunidade.getAutorId(),
                    oportunidade.getTitulo(), oportunidade.getDescricao(), oportunidade.getStatus(),
                    oportunidade.getVagas(), restantes, oportunidade.getInscricoesAte(), oportunidade.getCriadoEm(),
                    oportunidade.aceitaSolicitacoes(agora),
                    taxonomia.stream().filter(competencia -> exigidas.contains(competencia.id())).toList());
        }).toList();
    }
}
