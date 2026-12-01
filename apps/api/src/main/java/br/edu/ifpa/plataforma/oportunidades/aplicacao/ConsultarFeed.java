package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.dominio.Compatibilidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import br.edu.ifpa.plataforma.oportunidades.infra.FeedConsulta;
import br.edu.ifpa.plataforma.oportunidades.infra.OportunidadeRepository;
import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;
import br.edu.ifpa.plataforma.perfil.Perfis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Feed de oportunidades por compatibilidade de competências (RF-NUC-11). Só alunos. */
@Service
public class ConsultarFeed {

    public static final int MAXIMO_DE_ITENS = 20;

    /** @param semCompetencias perfil sem competências: itens só por ordem de publicação */
    public record Feed(boolean semCompetencias, List<Sugestao> itens) {
    }

    /** @param percentual Jaccard em %; 0 quando o perfil não tem competências */
    public record Sugestao(ResumoDaOportunidade oportunidade, int percentual,
                           List<CompetenciaDaTaxonomia> competenciasEmComum) {
    }

    private final FeedConsulta feed;
    private final OportunidadeRepository oportunidades;
    private final Resumos resumos;
    private final Perfis perfis;
    private final Acesso acesso;
    private final Clock relogio;

    ConsultarFeed(FeedConsulta feed, OportunidadeRepository oportunidades, Resumos resumos, Perfis perfis,
                  Acesso acesso, Clock relogio) {
        this.feed = feed;
        this.oportunidades = oportunidades;
        this.resumos = resumos;
        this.perfis = perfis;
        this.acesso = acesso;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Feed feed(UUID alunoId) {
        acesso.exigirAluno(alunoId);
        Set<UUID> doPerfil = perfis.competenciasDe(alunoId);
        LocalDate hoje = LocalDate.ofInstant(relogio.instant(), Oportunidade.FUSO_DO_CAMPUS);
        List<FeedConsulta.Candidata> candidatas = feed.ranquear(alunoId, doPerfil, hoje, MAXIMO_DE_ITENS);
        if (candidatas.isEmpty()) {
            return new Feed(doPerfil.isEmpty(), List.of());
        }

        Map<UUID, ResumoDaOportunidade> porId = resumos.de(
                        oportunidades.findAllById(candidatas.stream().map(FeedConsulta.Candidata::id).toList()))
                .stream().collect(Collectors.toMap(ResumoDaOportunidade::id, Function.identity()));
        List<Sugestao> itens = candidatas.stream()
                .filter(candidata -> porId.containsKey(candidata.id()))
                .map(candidata -> {
                    ResumoDaOportunidade resumo = porId.get(candidata.id());
                    return new Sugestao(resumo,
                            Compatibilidade.percentual(candidata.emComum(), doPerfil.size(), candidata.exigidas()),
                            resumo.competencias().stream()
                                    .filter(competencia -> doPerfil.contains(competencia.id())).toList());
                })
                .toList();
        return new Feed(doPerfil.isEmpty(), itens);
    }
}
