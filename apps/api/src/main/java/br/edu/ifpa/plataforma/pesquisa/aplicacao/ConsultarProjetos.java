package br.edu.ifpa.plataforma.pesquisa.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.MembroDaEquipe;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeDoAutor;
import br.edu.ifpa.plataforma.oportunidades.Oportunidades;
import br.edu.ifpa.plataforma.oportunidades.Pagina;
import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoRecebida;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import br.edu.ifpa.plataforma.perfil.Perfis;
import br.edu.ifpa.plataforma.perfil.ResumoDoPerfil;
import br.edu.ifpa.plataforma.pesquisa.dominio.Projeto;
import br.edu.ifpa.plataforma.pesquisa.infra.ProjetoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ConsultarProjetos {

    private final ProjetoRepository projetos;
    private final Oportunidades oportunidades;
    private final Perfis perfis;

    ConsultarProjetos(ProjetoRepository projetos, Oportunidades oportunidades, Perfis perfis) {
        this.projetos = projetos;
        this.oportunidades = oportunidades;
        this.perfis = perfis;
    }

    /**
     * Projetos abertos, mais recentes primeiro, 50 por página.
     *
     * @param area nula ou em branco: todas
     */
    @Transactional(readOnly = true)
    public Pagina<Projetos.Resumido> abertos(String busca, String area, int pagina) {
        List<UUID> daArea = area == null || area.isBlank() ? null : projetos.idsDaArea(area.strip());
        Pagina<ResumoDaOportunidade> encontradas =
                oportunidades.abertas(TipoOportunidade.PESQUISA, busca, daArea, pagina);
        Map<UUID, Projeto> porId = projetosDe(encontradas.itens().stream().map(ResumoDaOportunidade::id).toList());
        return encontradas.mapear(oportunidade -> new Projetos.Resumido(oportunidade, porId.get(oportunidade.id())));
    }

    /** Visível para qualquer conta com sessão, mesmo encerrado. */
    @Transactional(readOnly = true)
    public Projetos.Detalhado detalhe(UUID projetoId, UUID usuarioId) {
        Projeto projeto = projetos.findById(projetoId).orElseThrow(ProjetoNaoEncontrado::new);
        ResumoDaOportunidade oportunidade = oportunidades.buscar(projetoId).orElseThrow(ProjetoNaoEncontrado::new);
        Set<UUID> minhas = perfis.competenciasDe(usuarioId);
        ResumoDoPerfil autor = perfis.resumos(List.of(oportunidade.autorId())).get(oportunidade.autorId());
        return new Projetos.Detalhado(oportunidade, projeto, autor == null ? null : autor.nomeExibicao(),
                oportunidade.competencias().stream().filter(competencia -> minhas.contains(competencia.id())).toList(),
                oportunidades.situacao(projetoId, usuarioId));
    }

    /** Os projetos que o servidor publicou. Aluno: 403. */
    @Transactional(readOnly = true)
    public List<Projetos.DoAutor> doAutor(UUID autorId) {
        List<OportunidadeDoAutor> publicados = oportunidades.doAutor(TipoOportunidade.PESQUISA, autorId);
        Map<UUID, Projeto> porId = projetosDe(publicados.stream().map(publicado -> publicado.oportunidade().id())
                .toList());
        return publicados.stream()
                .map(publicado -> new Projetos.DoAutor(publicado, porId.get(publicado.oportunidade().id())))
                .toList();
    }

    /** Só o autor; para os demais, 404. */
    @Transactional(readOnly = true)
    public List<SolicitacaoRecebida> solicitacoes(UUID projetoId, UUID autorId) {
        exigirProjeto(projetoId);
        return oportunidades.solicitacoesRecebidas(projetoId, autorId);
    }

    /** Só participantes; para os demais, 404. */
    @Transactional(readOnly = true)
    public List<MembroDaEquipe> equipe(UUID projetoId, UUID usuarioId) {
        exigirProjeto(projetoId);
        return oportunidades.equipe(projetoId, usuarioId);
    }

    /** As áreas em que um projeto pode ser classificado: as da taxonomia de competências. */
    @Transactional(readOnly = true)
    public List<String> areas() {
        return perfis.areas();
    }

    private Map<UUID, Projeto> projetosDe(List<UUID> ids) {
        return projetos.findAllById(ids).stream().collect(Collectors.toMap(Projeto::getId, Function.identity()));
    }

    private void exigirProjeto(UUID projetoId) {
        if (!projetos.existsById(projetoId)) {
            throw new ProjetoNaoEncontrado();
        }
    }
}
