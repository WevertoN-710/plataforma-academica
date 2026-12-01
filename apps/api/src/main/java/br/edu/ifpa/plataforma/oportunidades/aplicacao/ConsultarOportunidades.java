package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.OportunidadeDoAutor;
import br.edu.ifpa.plataforma.oportunidades.Pagina;
import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.SituacaoNaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.StatusOportunidade;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Participante;
import br.edu.ifpa.plataforma.oportunidades.dominio.Textos;
import br.edu.ifpa.plataforma.oportunidades.infra.OportunidadeRepository;
import br.edu.ifpa.plataforma.oportunidades.infra.ParticipanteRepository;
import br.edu.ifpa.plataforma.oportunidades.infra.SolicitacaoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ConsultarOportunidades {

    public static final int ITENS_POR_PAGINA = 50;
    // Um termo maior que isto não é uma busca de verdade.
    private static final int TERMO_MAXIMO = 100;

    private final OportunidadeRepository oportunidades;
    private final SolicitacaoRepository solicitacoes;
    private final ParticipanteRepository participantes;
    private final Resumos resumos;
    private final Acesso acesso;

    ConsultarOportunidades(OportunidadeRepository oportunidades, SolicitacaoRepository solicitacoes,
                           ParticipanteRepository participantes, Resumos resumos, Acesso acesso) {
        this.oportunidades = oportunidades;
        this.solicitacoes = solicitacoes;
        this.participantes = participantes;
        this.resumos = resumos;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public Optional<ResumoDaOportunidade> buscar(UUID id) {
        return oportunidades.findById(id).map(resumos::de);
    }

    /**
     * Oportunidades abertas, mais recentes primeiro. O termo é buscado no título e na
     * descrição, sem diferenciar maiúsculas nem acentos.
     *
     * @param restritasA se não for nulo, só oportunidades com esses ids (filtro de quem chama)
     * @param pagina     começa em 0
     */
    @Transactional(readOnly = true)
    public Pagina<ResumoDaOportunidade> abertas(TipoOportunidade tipo, String termo, Collection<UUID> restritasA,
                                                int pagina) {
        int numero = Math.max(0, pagina);
        Pageable pedido = PageRequest.of(numero, ITENS_POR_PAGINA,
                Sort.by(Sort.Order.desc("criadoEm"), Sort.Order.asc("id")));
        String normalizado = termo == null || termo.isBlank() ? null : Textos.normalizarParaBusca(termo);
        if ((normalizado != null && normalizado.length() > TERMO_MAXIMO)
                || (restritasA != null && restritasA.isEmpty())) {
            return new Pagina<>(List.of(), numero, 0);
        }

        var aberta = StatusOportunidade.ABERTA;
        Page<Oportunidade> encontradas;
        if (normalizado == null && restritasA == null) {
            encontradas = oportunidades.findByTipoAndStatus(tipo, aberta, pedido);
        } else if (restritasA == null) {
            encontradas = oportunidades.findByTipoAndStatusAndTextoBuscaContaining(tipo, aberta, normalizado, pedido);
        } else if (normalizado == null) {
            encontradas = oportunidades.findByTipoAndStatusAndIdIn(tipo, aberta, restritasA, pedido);
        } else {
            encontradas = oportunidades.findByTipoAndStatusAndTextoBuscaContainingAndIdIn(tipo, aberta, normalizado,
                    restritasA, pedido);
        }
        return new Pagina<>(resumos.de(encontradas.getContent()), numero, encontradas.getTotalPages());
    }

    /** As oportunidades que o servidor publicou, mais recentes primeiro. Aluno: 403. */
    @Transactional(readOnly = true)
    public List<OportunidadeDoAutor> doAutor(TipoOportunidade tipo, UUID autorId) {
        acesso.exigirServidor(autorId);
        List<Oportunidade> publicadas = oportunidades.findByTipoAndAutorIdOrderByCriadoEmDesc(tipo, autorId);
        if (publicadas.isEmpty()) {
            return List.of();
        }
        Map<UUID, Long> pendentes = solicitacoes.pendentesPorOportunidade(
                        publicadas.stream().map(Oportunidade::getId).toList()).stream()
                .collect(Collectors.toMap(SolicitacaoRepository.PendentesPorOportunidade::getOportunidadeId,
                        SolicitacaoRepository.PendentesPorOportunidade::getPendentes));
        return resumos.de(publicadas).stream()
                .map(resumo -> new OportunidadeDoAutor(resumo, pendentes.getOrDefault(resumo.id(), 0L)))
                .toList();
    }

    /** Papel na equipe e a solicitação mais recente da pessoa nesta oportunidade. */
    @Transactional(readOnly = true)
    public SituacaoNaOportunidade situacao(UUID oportunidadeId, UUID usuarioId) {
        var papel = participantes.buscar(oportunidadeId, usuarioId).map(Participante::getPapel).orElse(null);
        var ultima = solicitacoes.findFirstByOportunidadeIdAndSolicitanteIdOrderByCriadaEmDesc(oportunidadeId,
                        usuarioId)
                .map(solicitacao -> ManterSolicitacoes.doUsuario(solicitacao, null))
                .orElse(null);
        return new SituacaoNaOportunidade(papel, ultima);
    }
}
