package br.edu.ifpa.plataforma.perfil.aplicacao;

import br.edu.ifpa.plataforma.identidade.Contas;
import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import br.edu.ifpa.plataforma.perfil.dominio.Perfil;
import br.edu.ifpa.plataforma.perfil.infra.CompetenciaRepository;
import br.edu.ifpa.plataforma.perfil.infra.CursoRepository;
import br.edu.ifpa.plataforma.perfil.infra.PerfilRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConsultarPerfil {

    private final PerfilRepository perfis;
    private final CursoRepository cursos;
    private final CompetenciaRepository competencias;
    private final Contas contas;

    ConsultarPerfil(PerfilRepository perfis, CursoRepository cursos, CompetenciaRepository competencias,
                    Contas contas) {
        this.perfis = perfis;
        this.cursos = cursos;
        this.competencias = competencias;
        this.contas = contas;
    }

    /** Perfil da própria conta; vazio enquanto ela não o criou. */
    @Transactional(readOnly = true)
    public Optional<PerfilDetalhado> proprio(UUID usuarioId) {
        return perfis.findById(usuarioId).map(this::detalhar);
    }

    /**
     * Perfil de outra pessoa. Vazio se não existe ou se a conta não está ativa: um perfil
     * de conta suspensa ou excluída não aparece para ninguém.
     */
    @Transactional(readOnly = true)
    public Optional<PerfilDetalhado> deOutraPessoa(UUID usuarioId) {
        if (contas.ativa(usuarioId).isEmpty()) {
            return Optional.empty();
        }
        return perfis.findById(usuarioId).map(this::detalhar);
    }

    PerfilDetalhado detalhar(Perfil perfil) {
        var curso = perfil.getCursoId() == null ? null : cursos.findById(perfil.getCursoId()).orElseThrow();
        List<Competencia> escolhidas = perfil.getCompetencias().isEmpty()
                ? List.of()
                : competencias.findByIdInOrderByAreaAscNomeAsc(perfil.getCompetencias());
        return new PerfilDetalhado(perfil, curso, escolhidas);
    }
}
