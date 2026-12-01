package br.edu.ifpa.plataforma.pesquisa.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.Contas;
import br.edu.ifpa.plataforma.oportunidades.NovaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.Oportunidades;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoDoUsuario;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import br.edu.ifpa.plataforma.perfil.Perfis;
import br.edu.ifpa.plataforma.pesquisa.dominio.Projeto;
import br.edu.ifpa.plataforma.pesquisa.infra.ProjetoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ManterProjetos {

    private final ProjetoRepository projetos;
    private final Oportunidades oportunidades;
    private final Perfis perfis;
    private final Contas contas;
    private final Auditoria auditoria;

    ManterProjetos(ProjetoRepository projetos, Oportunidades oportunidades, Perfis perfis, Contas contas,
                   Auditoria auditoria) {
        this.projetos = projetos;
        this.oportunidades = oportunidades;
        this.perfis = perfis;
        this.contas = contas;
        this.auditoria = auditoria;
    }

    /**
     * Publica o projeto: a oportunidade (com o autor na equipe) e o projeto, na mesma
     * transação. Só servidores; aluno recebe 403 antes de qualquer conferência dos dados.
     *
     * @return o id do projeto, o mesmo da oportunidade
     */
    @Transactional
    public UUID publicar(UUID autorId, Projetos.Novo novo) {
        var conta = contas.ativa(autorId)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
        if (conta.aluno()) {
            throw new AccessDeniedException("Só servidores publicam projetos");
        }
        Projeto.conferirClassificacao(novo.modalidade(), novo.area(), perfis.areas());
        String orientador = Projeto.conferirOrientador(novo.orientadorNome());

        UUID id = oportunidades.publicar(new NovaOportunidade(TipoOportunidade.PESQUISA, autorId, novo.titulo(),
                novo.descricao(), novo.vagas(), novo.inscricoesAte(), novo.competencias()));
        projetos.save(Projeto.novo(id, novo.modalidade(), novo.area(), orientador));

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.PROJETO_PUBLICADO)
                .comAtor(autorId)
                .comAlvo(AlvoAuditado.PROJETO, id));
        return id;
    }

    /** Só o autor; para os demais, 404. */
    @Transactional
    public void encerrar(UUID projetoId, UUID usuarioId) {
        exigirProjeto(projetoId);
        oportunidades.encerrar(projetoId, usuarioId);
    }

    /** Só alunos. */
    @Transactional
    public SolicitacaoDoUsuario solicitar(UUID projetoId, UUID alunoId, String mensagem) {
        exigirProjeto(projetoId);
        return oportunidades.solicitar(projetoId, alunoId, mensagem);
    }

    private void exigirProjeto(UUID projetoId) {
        if (!projetos.existsById(projetoId)) {
            throw new ProjetoNaoEncontrado();
        }
    }
}
