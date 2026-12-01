package br.edu.ifpa.plataforma.perfil.aplicacao;

import br.edu.ifpa.plataforma.identidade.Contas;
import br.edu.ifpa.plataforma.identidade.ResumoDaConta;
import br.edu.ifpa.plataforma.perfil.dominio.DadosDoPerfil;
import br.edu.ifpa.plataforma.perfil.dominio.Perfil;
import br.edu.ifpa.plataforma.perfil.dominio.PerfilInvalido;
import br.edu.ifpa.plataforma.perfil.infra.CompetenciaRepository;
import br.edu.ifpa.plataforma.perfil.infra.CursoRepository;
import br.edu.ifpa.plataforma.perfil.infra.PerfilRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Cada conta altera só o próprio perfil: o id vem sempre da sessão, nunca do pedido.
 */
@Service
public class ManterPerfil {

    private final PerfilRepository perfis;
    private final CursoRepository cursos;
    private final CompetenciaRepository competencias;
    private final ConsultarPerfil consultar;
    private final Contas contas;
    private final Clock relogio;

    ManterPerfil(PerfilRepository perfis, CursoRepository cursos, CompetenciaRepository competencias,
                 ConsultarPerfil consultar, Contas contas, Clock relogio) {
        this.perfis = perfis;
        this.cursos = cursos;
        this.competencias = competencias;
        this.consultar = consultar;
        this.contas = contas;
        this.relogio = relogio;
    }

    /**
     * Cria o perfil ou atualiza nome, curso, período e apresentação. As competências não mudam.
     *
     * @throws PerfilInvalido campos fora das regras ou curso inexistente
     */
    @Transactional
    public PerfilDetalhado salvar(UUID usuarioId, String nomeExibicao, UUID cursoId, String periodo,
                                  String apresentacao) {
        ResumoDaConta conta = contaAtiva(usuarioId);
        DadosDoPerfil dados = DadosDoPerfil.conferir(nomeExibicao, cursoId, periodo, apresentacao, conta.aluno());
        if (dados.cursoId() != null && !cursos.existsById(dados.cursoId())) {
            throw new PerfilInvalido("Curso não encontrado.");
        }

        var agora = relogio.instant();
        Perfil perfil = perfis.findById(usuarioId)
                .map(existente -> {
                    existente.atualizar(dados, agora);
                    return existente;
                })
                .orElseGet(() -> Perfil.novo(usuarioId, dados, agora));
        return consultar.detalhar(perfis.save(perfil));
    }

    /**
     * Substitui a lista inteira de competências. Nada é gravado se algum id for inválido.
     *
     * @throws PerfilInvalido      acima do limite, id repetido ou fora da taxonomia
     * @throws PerfilNaoEncontrado o perfil ainda não foi criado
     */
    @Transactional
    public PerfilDetalhado definirCompetencias(UUID usuarioId, List<UUID> escolhidas) {
        contaAtiva(usuarioId);
        Set<UUID> conferidas = Perfil.conferirEscolha(escolhidas);
        if (!conferidas.isEmpty() && competencias.countByIdIn(conferidas) != conferidas.size()) {
            throw new PerfilInvalido("A lista contém uma competência que não existe.");
        }

        Perfil perfil = perfis.findById(usuarioId).orElseThrow(PerfilNaoEncontrado::new);
        perfil.substituirCompetencias(conferidas, relogio.instant());
        return consultar.detalhar(perfis.save(perfil));
    }

    // Conta suspensa com a sessão ainda aberta: 401, como no GET /me.
    private ResumoDaConta contaAtiva(UUID usuarioId) {
        return contas.ativa(usuarioId)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
    }
}
