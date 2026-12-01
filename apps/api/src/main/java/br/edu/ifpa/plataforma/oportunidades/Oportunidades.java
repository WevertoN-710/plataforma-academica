package br.edu.ifpa.plataforma.oportunidades;

import br.edu.ifpa.plataforma.oportunidades.aplicacao.ConsultarEquipe;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ConsultarOportunidades;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ManterOportunidades;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ManterSolicitacoes;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API pública do módulo para os módulos de cada tipo de oportunidade, como pesquisa (ADR
 * 0025). As regras de acesso ficam aqui dentro: tipo de conta errado responde 403, recurso
 * de outra pessoa responde 404.
 */
@Service
public class Oportunidades {

    private final ManterOportunidades manter;
    private final ConsultarOportunidades consultar;
    private final ManterSolicitacoes solicitacoes;
    private final ConsultarEquipe equipe;

    Oportunidades(ManterOportunidades manter, ConsultarOportunidades consultar, ManterSolicitacoes solicitacoes,
                  ConsultarEquipe equipe) {
        this.manter = manter;
        this.consultar = consultar;
        this.solicitacoes = solicitacoes;
        this.equipe = equipe;
    }

    /** Só servidores. Junta-se à transação de quem chama. */
    public UUID publicar(NovaOportunidade nova) {
        return manter.publicar(nova);
    }

    /** Só o autor. */
    public void encerrar(UUID oportunidadeId, UUID usuarioId) {
        manter.encerrar(oportunidadeId, usuarioId);
    }

    public Optional<ResumoDaOportunidade> buscar(UUID oportunidadeId) {
        return consultar.buscar(oportunidadeId);
    }

    /** @param restritasA nulo: sem filtro de ids */
    public Pagina<ResumoDaOportunidade> abertas(TipoOportunidade tipo, String termo, Collection<UUID> restritasA,
                                                int pagina) {
        return consultar.abertas(tipo, termo, restritasA, pagina);
    }

    /** Só servidores. */
    public List<OportunidadeDoAutor> doAutor(TipoOportunidade tipo, UUID autorId) {
        return consultar.doAutor(tipo, autorId);
    }

    public SituacaoNaOportunidade situacao(UUID oportunidadeId, UUID usuarioId) {
        return consultar.situacao(oportunidadeId, usuarioId);
    }

    /** Só alunos. */
    public SolicitacaoDoUsuario solicitar(UUID oportunidadeId, UUID alunoId, String mensagem) {
        return solicitacoes.solicitar(oportunidadeId, alunoId, mensagem);
    }

    /** Só o autor da oportunidade; para os demais, 404. Mesmas regras da rota de aceite. */
    public void aceitar(UUID solicitacaoId, UUID autorId) {
        solicitacoes.aceitar(solicitacaoId, autorId);
    }

    /** Só o autor da oportunidade; para os demais, 404. */
    public void recusar(UUID solicitacaoId, UUID autorId) {
        solicitacoes.recusar(solicitacaoId, autorId);
    }

    /** Só o autor. */
    public List<SolicitacaoRecebida> solicitacoesRecebidas(UUID oportunidadeId, UUID autorId) {
        return solicitacoes.recebidas(oportunidadeId, autorId);
    }

    /** Só participantes. */
    public List<MembroDaEquipe> equipe(UUID oportunidadeId, UUID usuarioId) {
        return equipe.equipe(oportunidadeId, usuarioId);
    }
}
