package br.edu.ifpa.plataforma.oportunidades.web;

import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ConsultarFeed;
import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Feed do aluno (RF-NUC-11). Exige sessão (regra geral); servidor: 403. */
@RestController
class FeedController {

    private final ConsultarFeed feed;

    FeedController(ConsultarFeed feed) {
        this.feed = feed;
    }

    @GetMapping("/api/v1/feed")
    FeedResponse feed(Authentication autenticado) {
        return FeedResponse.de(feed.feed(UUID.fromString(autenticado.getName())));
    }

    record FeedResponse(boolean semCompetencias, List<SugestaoResponse> itens) {

        static FeedResponse de(ConsultarFeed.Feed feed) {
            return new FeedResponse(feed.semCompetencias(), feed.itens().stream().map(SugestaoResponse::de).toList());
        }
    }

    record SugestaoResponse(UUID id, TipoOportunidade tipo, String titulo, String descricao, int vagas,
                            int vagasRestantes, LocalDate inscricoesAte, Instant criadoEm, int percentual,
                            List<CompetenciaResponse> competencias, List<CompetenciaResponse> competenciasEmComum) {

        static SugestaoResponse de(ConsultarFeed.Sugestao sugestao) {
            ResumoDaOportunidade o = sugestao.oportunidade();
            return new SugestaoResponse(o.id(), o.tipo(), o.titulo(), o.descricao(), o.vagas(), o.vagasRestantes(),
                    o.inscricoesAte(), o.criadoEm(), sugestao.percentual(), CompetenciaResponse.de(o.competencias()),
                    CompetenciaResponse.de(sugestao.competenciasEmComum()));
        }
    }

    record CompetenciaResponse(UUID id, String nome, String area) {

        static List<CompetenciaResponse> de(List<CompetenciaDaTaxonomia> competencias) {
            return competencias.stream().map(c -> new CompetenciaResponse(c.id(), c.nome(), c.area())).toList();
        }
    }
}
