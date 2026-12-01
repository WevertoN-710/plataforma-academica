package br.edu.ifpa.plataforma.perfil.aplicacao;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import br.edu.ifpa.plataforma.perfil.infra.CompetenciaRepository;
import br.edu.ifpa.plataforma.perfil.infra.CursoRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cursos e taxonomia de competências, ambos fixos e carregados por migração. */
@Service
public class ConsultarCatalogo {

    public static final int MAXIMO_DE_RESULTADOS = 50;
    // Maior que o nome mais longo possível: um termo maior não encontraria nada.
    private static final int TERMO_MAXIMO = 60;

    private final CursoRepository cursos;
    private final CompetenciaRepository competencias;

    ConsultarCatalogo(CursoRepository cursos, CompetenciaRepository competencias) {
        this.cursos = cursos;
        this.competencias = competencias;
    }

    @Transactional(readOnly = true)
    public List<Curso> cursos() {
        return cursos.findAllByOrderByNivelAscNomeAsc();
    }

    /**
     * Competências cujo nome contém o termo, sem diferenciar maiúsculas nem acentos,
     * ordenadas por área e nome. Sem termo, as primeiras da taxonomia.
     */
    @Transactional(readOnly = true)
    public List<Competencia> buscarCompetencias(String termo) {
        Limit limite = Limit.of(MAXIMO_DE_RESULTADOS);
        if (termo == null || termo.isBlank()) {
            return competencias.findAllByOrderByAreaAscNomeAsc(limite);
        }
        String normalizado = Competencia.normalizarParaBusca(termo);
        if (normalizado.length() > TERMO_MAXIMO) {
            return List.of();
        }
        return competencias.findByNomeBuscaContainingOrderByAreaAscNomeAsc(normalizado, limite);
    }
}
