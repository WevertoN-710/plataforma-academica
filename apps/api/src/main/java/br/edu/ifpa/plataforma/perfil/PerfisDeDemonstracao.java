package br.edu.ifpa.plataforma.perfil;

import br.edu.ifpa.plataforma.perfil.aplicacao.ManterPerfil;
import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import br.edu.ifpa.plataforma.perfil.infra.CompetenciaRepository;
import br.edu.ifpa.plataforma.perfil.infra.CursoRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Criação de perfis para a carga de demonstração (tarefa 13), pelos mesmos casos de uso da
 * tela. Curso e competências chegam pelo nome da taxonomia. <b>Só existe com os perfis
 * {@code demo} e {@code dev} ativos juntos.</b>
 */
@Service
@Profile("demo & dev")
public class PerfisDeDemonstracao {

    private final ManterPerfil manter;
    private final CursoRepository cursos;
    private final CompetenciaRepository competencias;

    PerfisDeDemonstracao(ManterPerfil manter, CursoRepository cursos, CompetenciaRepository competencias) {
        this.manter = manter;
        this.cursos = cursos;
        this.competencias = competencias;
    }

    /**
     * @param curso nome exato do curso; nulo para servidor
     * @throws IllegalArgumentException curso ou competência fora da taxonomia
     */
    @Transactional
    public void criar(UUID usuarioId, String nomeExibicao, String curso, String periodo, String apresentacao,
                      List<String> nomesDasCompetencias) {
        UUID cursoId = curso == null ? null : cursos.findAllByOrderByNivelAscNomeAsc().stream()
                .filter(existente -> existente.getNome().equals(curso)).map(Curso::getId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Curso fora do catálogo: " + curso));
        List<UUID> escolhidas = competencias(nomesDasCompetencias);

        manter.salvar(usuarioId, nomeExibicao, cursoId, periodo, apresentacao);
        manter.definirCompetencias(usuarioId, escolhidas);
    }

    /** Ids das competências com esses nomes, na mesma ordem. */
    @Transactional(readOnly = true)
    public List<UUID> competencias(List<String> nomes) {
        Map<String, UUID> taxonomia = competencias.findAllByOrderByAreaAscNomeAsc(Limit.unlimited()).stream()
                .collect(Collectors.toMap(Competencia::getNome, Competencia::getId));
        return nomes.stream().map(nome -> {
            UUID id = taxonomia.get(nome);
            if (id == null) {
                throw new IllegalArgumentException("Competência fora da taxonomia: " + nome);
            }
            return id;
        }).toList();
    }
}
