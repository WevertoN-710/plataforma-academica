package br.edu.ifpa.plataforma.perfil;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import br.edu.ifpa.plataforma.perfil.dominio.Perfil;
import br.edu.ifpa.plataforma.perfil.infra.CompetenciaRepository;
import br.edu.ifpa.plataforma.perfil.infra.CursoRepository;
import br.edu.ifpa.plataforma.perfil.infra.PerfilRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** API pública do módulo perfil para os outros módulos (ADR 0025): taxonomia e perfis. */
@Service
public class Perfis {

    private final PerfilRepository perfis;
    private final CursoRepository cursos;
    private final CompetenciaRepository competencias;

    Perfis(PerfilRepository perfis, CursoRepository cursos, CompetenciaRepository competencias) {
        this.perfis = perfis;
        this.cursos = cursos;
        this.competencias = competencias;
    }

    /** As competências da taxonomia com esses ids, por área e nome. Ids desconhecidos ficam de fora. */
    @Transactional(readOnly = true)
    public List<CompetenciaDaTaxonomia> competencias(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return competencias.findByIdInOrderByAreaAscNomeAsc(ids).stream().map(Perfis::resumo).toList();
    }

    /** As áreas da taxonomia, em ordem alfabética. */
    @Transactional(readOnly = true)
    public List<String> areas() {
        return competencias.areas();
    }

    /** Ids das competências do perfil; vazio se a conta não tem perfil. */
    @Transactional(readOnly = true)
    public Set<UUID> competenciasDe(UUID usuarioId) {
        return perfis.findById(usuarioId).map(Perfil::getCompetencias).orElse(Set.of());
    }

    /** Resumo dos perfis existentes entre esses usuários, por id. Quem não tem perfil fica de fora. */
    @Transactional(readOnly = true)
    public Map<UUID, ResumoDoPerfil> resumos(Collection<UUID> usuarioIds) {
        if (usuarioIds.isEmpty()) {
            return Map.of();
        }
        List<Perfil> encontrados = perfis.findAllById(new HashSet<>(usuarioIds));
        Set<UUID> idsDeCursos = new HashSet<>();
        Set<UUID> idsDeCompetencias = new HashSet<>();
        for (Perfil perfil : encontrados) {
            if (perfil.getCursoId() != null) {
                idsDeCursos.add(perfil.getCursoId());
            }
            idsDeCompetencias.addAll(perfil.getCompetencias());
        }
        Map<UUID, String> nomesDosCursos = cursos.findAllById(idsDeCursos).stream()
                .collect(Collectors.toMap(Curso::getId, Curso::nomeParaExibicao));
        List<CompetenciaDaTaxonomia> taxonomia = competencias(idsDeCompetencias);

        var resumos = new HashMap<UUID, ResumoDoPerfil>();
        for (Perfil perfil : encontrados) {
            Set<UUID> doPerfil = perfil.getCompetencias();
            resumos.put(perfil.getUsuarioId(), new ResumoDoPerfil(perfil.getUsuarioId(), perfil.getNomeExibicao(),
                    nomesDosCursos.get(perfil.getCursoId()),
                    taxonomia.stream().filter(competencia -> doPerfil.contains(competencia.id())).toList()));
        }
        return resumos;
    }

    private static CompetenciaDaTaxonomia resumo(Competencia competencia) {
        return new CompetenciaDaTaxonomia(competencia.getId(), competencia.getNome(), competencia.getArea());
    }
}
