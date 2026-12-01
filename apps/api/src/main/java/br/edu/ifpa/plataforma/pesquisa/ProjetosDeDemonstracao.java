package br.edu.ifpa.plataforma.pesquisa;

import br.edu.ifpa.plataforma.pesquisa.aplicacao.ManterProjetos;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.Projetos;
import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Projetos para a carga de demonstração (tarefa 13), pelos mesmos casos de uso das rotas,
 * com as mesmas regras e a mesma auditoria. <b>Só existe com os perfis
 * {@code demo} e {@code dev} ativos juntos.</b>
 */
@Service
@Profile("demo & dev")
public class ProjetosDeDemonstracao {

    private final ManterProjetos manter;

    ProjetosDeDemonstracao(ManterProjetos manter) {
        this.manter = manter;
    }

    /** @param extensao {@code true} para extensão, {@code false} para pesquisa */
    public UUID publicar(UUID autorId, String titulo, String descricao, boolean extensao, String area,
                         String orientadorNome, int vagas, LocalDate inscricoesAte, List<UUID> competencias) {
        return manter.publicar(autorId, new Projetos.Novo(titulo, descricao,
                extensao ? Modalidade.EXTENSAO : Modalidade.PESQUISA, area, orientadorNome, vagas, inscricoesAte,
                competencias));
    }

    public void encerrar(UUID projetoId, UUID autorId) {
        manter.encerrar(projetoId, autorId);
    }

    /** @return o id da solicitação */
    public UUID solicitar(UUID projetoId, UUID alunoId, String mensagem) {
        return manter.solicitar(projetoId, alunoId, mensagem).id();
    }
}
