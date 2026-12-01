package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.oportunidades.ConflitoNaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoDoUsuario;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoRecebida;
import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Participante;
import br.edu.ifpa.plataforma.oportunidades.dominio.Solicitacao;
import br.edu.ifpa.plataforma.oportunidades.infra.OportunidadeRepository;
import br.edu.ifpa.plataforma.oportunidades.infra.ParticipanteRepository;
import br.edu.ifpa.plataforma.oportunidades.infra.SolicitacaoRepository;
import br.edu.ifpa.plataforma.perfil.Perfis;
import br.edu.ifpa.plataforma.perfil.ResumoDoPerfil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Solicitações de ingresso (RF-PES-04 a 06). Quem não é o autor da oportunidade, nem o
 * solicitante, não enxerga a solicitação: 404, nunca 403 (RNF-SEG-06).
 */
@Service
public class ManterSolicitacoes {

    /** No máximo 5 solicitações pendentes por aluno (RN-06). */
    public static final int MAXIMO_DE_PENDENTES = 5;

    private final OportunidadeRepository oportunidades;
    private final SolicitacaoRepository solicitacoes;
    private final ParticipanteRepository participantes;
    private final Perfis perfis;
    private final Acesso acesso;
    private final Auditoria auditoria;
    private final Clock relogio;

    ManterSolicitacoes(OportunidadeRepository oportunidades, SolicitacaoRepository solicitacoes,
                       ParticipanteRepository participantes, Perfis perfis, Acesso acesso, Auditoria auditoria,
                       Clock relogio) {
        this.oportunidades = oportunidades;
        this.solicitacoes = solicitacoes;
        this.participantes = participantes;
        this.perfis = perfis;
        this.acesso = acesso;
        this.auditoria = auditoria;
        this.relogio = relogio;
    }

    /**
     * Aluno pede para entrar. Servidor: 403. O perfil incompleto não impede.
     *
     * @throws OportunidadeNaoEncontrada a oportunidade não existe
     * @throws OportunidadeInvalida      já participa, inscrições encerradas, limite de pendentes ou mensagem
     * @throws ConflitoNaOportunidade    já há uma solicitação pendente do aluno nesta oportunidade
     */
    @Transactional
    public SolicitacaoDoUsuario solicitar(UUID oportunidadeId, UUID alunoId, String mensagem) {
        acesso.exigirAluno(alunoId);
        var agora = relogio.instant();
        Oportunidade oportunidade = oportunidades.findById(oportunidadeId)
                .orElseThrow(OportunidadeNaoEncontrada::new);
        Solicitacao nova = Solicitacao.nova(oportunidadeId, alunoId, mensagem, agora);

        if (oportunidade.ehAutor(alunoId) || participantes.buscar(oportunidadeId, alunoId).isPresent()) {
            throw new OportunidadeInvalida("Você já faz parte desta equipe.");
        }
        if (!oportunidade.aceitaSolicitacoes(agora)) {
            throw new OportunidadeInvalida("As inscrições estão encerradas.");
        }
        if (solicitacoes.existsByOportunidadeIdAndSolicitanteIdAndStatus(oportunidadeId, alunoId,
                StatusSolicitacao.PENDENTE)) {
            throw duplicada();
        }
        if (solicitacoes.countBySolicitanteIdAndStatus(alunoId, StatusSolicitacao.PENDENTE) >= MAXIMO_DE_PENDENTES) {
            throw new OportunidadeInvalida(("Você já tem %d solicitações pendentes. Aguarde uma resposta ou "
                    + "cancele uma delas.").formatted(MAXIMO_DE_PENDENTES));
        }

        try {
            // Dois pedidos ao mesmo tempo passam pela conferência acima; o índice único
            // parcial barra o segundo.
            return doUsuario(solicitacoes.saveAndFlush(nova), oportunidade.getTitulo());
        } catch (DataIntegrityViolationException e) {
            throw duplicada();
        }
    }

    /** O solicitante cancela a própria solicitação pendente. Para os demais: 404. */
    @Transactional
    public void cancelar(UUID solicitacaoId, UUID usuarioId) {
        acesso.contaAtiva(usuarioId);
        Solicitacao solicitacao = solicitacoes.findById(solicitacaoId)
                .filter(encontrada -> encontrada.getSolicitanteId().equals(usuarioId))
                .orElseThrow(SolicitacaoNaoEncontrada::new);
        solicitacao.cancelar(relogio.instant());
        gravar(solicitacao);
    }

    /**
     * O autor aceita: confere a vaga, cria o participante e marca a solicitação como aceita,
     * tudo numa transação com a oportunidade bloqueada (RN-08, RNF-SEG-30). Dois aceites
     * simultâneos para a última vaga: o segundo espera o primeiro terminar, vê a vaga
     * ocupada e recebe 409.
     *
     * @throws SolicitacaoNaoEncontrada não existe ou quem pediu não é o autor
     * @throws ConflitoNaOportunidade   não está pendente ou não há vaga
     */
    @Transactional
    public void aceitar(UUID solicitacaoId, UUID autorId) {
        acesso.contaAtiva(autorId);
        // Primeiro só o id da oportunidade, para bloqueá-la antes de ler a solicitação: assim
        // a solicitação é lida depois de qualquer aceite concorrente já ter terminado.
        UUID oportunidadeId = solicitacoes.oportunidadeDa(solicitacaoId).orElseThrow(SolicitacaoNaoEncontrada::new);
        Oportunidade oportunidade = oportunidades.findByIdParaAtualizar(oportunidadeId)
                .filter(encontrada -> encontrada.ehAutor(autorId))
                .orElseThrow(SolicitacaoNaoEncontrada::new);
        Solicitacao solicitacao = solicitacoes.findById(solicitacaoId).orElseThrow(SolicitacaoNaoEncontrada::new);

        if (!solicitacao.pendente()) {
            throw new ConflitoNaOportunidade("Esta solicitação já foi respondida ou cancelada.");
        }
        if (participantes.contar(oportunidadeId, PapelNaEquipe.MEMBRO) >= oportunidade.getVagas()) {
            throw new ConflitoNaOportunidade("Não há vagas restantes. A solicitação continua pendente.");
        }
        if (participantes.buscar(oportunidadeId, solicitacao.getSolicitanteId()).isPresent()) {
            throw new ConflitoNaOportunidade("Esta pessoa já faz parte da equipe.");
        }
        var agora = relogio.instant();
        solicitacao.aceitar(agora);
        participantes.save(Participante.membro(oportunidadeId, solicitacao.getSolicitanteId(), agora));
        gravar(solicitacao);

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.SOLICITACAO_ACEITA)
                .comAtor(autorId)
                .comAlvo(AlvoAuditado.SOLICITACAO, solicitacaoId));
    }

    /** O autor recusa. Para os demais: 404. Não pendente: 409. */
    @Transactional
    public void recusar(UUID solicitacaoId, UUID autorId) {
        acesso.contaAtiva(autorId);
        Solicitacao solicitacao = solicitacoes.findById(solicitacaoId).orElseThrow(SolicitacaoNaoEncontrada::new);
        oportunidades.findById(solicitacao.getOportunidadeId())
                .filter(oportunidade -> oportunidade.ehAutor(autorId))
                .orElseThrow(SolicitacaoNaoEncontrada::new);
        solicitacao.recusar(relogio.instant());
        gravar(solicitacao);

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.SOLICITACAO_RECUSADA)
                .comAtor(autorId)
                .comAlvo(AlvoAuditado.SOLICITACAO, solicitacaoId));
    }

    /**
     * Solicitações recebidas numa oportunidade, pendentes primeiro e depois as mais
     * recentes. Só o autor; para os demais, a oportunidade "não existe" (404).
     */
    @Transactional(readOnly = true)
    public List<SolicitacaoRecebida> recebidas(UUID oportunidadeId, UUID autorId) {
        acesso.contaAtiva(autorId);
        oportunidades.findById(oportunidadeId)
                .filter(oportunidade -> oportunidade.ehAutor(autorId))
                .orElseThrow(OportunidadeNaoEncontrada::new);
        List<Solicitacao> encontradas = solicitacoes.findByOportunidadeIdOrderByCriadaEmDesc(oportunidadeId);
        Map<UUID, ResumoDoPerfil> perfisDosSolicitantes = perfis.resumos(
                encontradas.stream().map(Solicitacao::getSolicitanteId).toList());

        return encontradas.stream()
                .sorted(Comparator.comparing((Solicitacao solicitacao) -> !solicitacao.pendente()))
                .map(solicitacao -> {
                    ResumoDoPerfil perfil = perfisDosSolicitantes.get(solicitacao.getSolicitanteId());
                    return new SolicitacaoRecebida(solicitacao.getId(), solicitacao.getStatus(),
                            solicitacao.getMensagem(), solicitacao.getCriadaEm(), solicitacao.getRespondidaEm(),
                            solicitacao.getSolicitanteId(),
                            perfil == null ? null : perfil.nomeExibicao(),
                            perfil == null ? null : perfil.curso(),
                            perfil == null ? List.of() : perfil.competencias());
                })
                .toList();
    }

    /** As solicitações do aluno, mais recentes primeiro. Servidor: 403. */
    @Transactional(readOnly = true)
    public List<SolicitacaoDoUsuario> minhas(UUID alunoId) {
        acesso.exigirAluno(alunoId);
        List<Solicitacao> minhas = solicitacoes.findBySolicitanteIdOrderByCriadaEmDesc(alunoId);
        Map<UUID, String> titulos = oportunidades.findAllById(
                        minhas.stream().map(Solicitacao::getOportunidadeId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Oportunidade::getId, Oportunidade::getTitulo));
        return minhas.stream()
                .map(solicitacao -> doUsuario(solicitacao, titulos.get(solicitacao.getOportunidadeId())))
                .toList();
    }

    static SolicitacaoDoUsuario doUsuario(Solicitacao solicitacao, String titulo) {
        return new SolicitacaoDoUsuario(solicitacao.getId(), solicitacao.getOportunidadeId(), titulo,
                solicitacao.getStatus(), solicitacao.getMensagem(), solicitacao.getCriadaEm(),
                solicitacao.getRespondidaEm());
    }

    // A versão da solicitação barra respostas simultâneas (aceite e cancelamento, por exemplo).
    private void gravar(Solicitacao solicitacao) {
        try {
            solicitacoes.saveAndFlush(solicitacao);
        } catch (OptimisticLockingFailureException e) {
            throw new ConflitoNaOportunidade(
                    "A solicitação foi alterada por outra pessoa. Recarregue a página e tente novamente.");
        }
    }

    private static ConflitoNaOportunidade duplicada() {
        return new ConflitoNaOportunidade("Você já tem uma solicitação pendente para esta oportunidade.");
    }
}
