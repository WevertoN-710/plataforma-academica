package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.pesquisa.aplicacao.ConsultarProjetos;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.ManterProjetos;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.ProjetoNaoEncontrado;
import br.edu.ifpa.plataforma.pesquisa.aplicacao.Projetos;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rotas de projetos (módulo I). Todas exigem sessão (regra geral do SecurityConfig); o tipo
 * de conta e a propriedade são conferidos nos casos de uso.
 */
@RestController
class ProjetosController {

    private final ManterProjetos manter;
    private final ConsultarProjetos consultar;

    ProjetosController(ManterProjetos manter, ConsultarProjetos consultar) {
        this.manter = manter;
        this.consultar = consultar;
    }

    @GetMapping("/api/v1/projetos")
    PaginaResponse<ProjetoResumidoResponse> abertos(@RequestParam(required = false) String busca,
                                            @RequestParam(required = false) String area,
                                            @RequestParam(defaultValue = "0") int page) {
        return PaginaResponse.de(consultar.abertos(busca, area, page), ProjetoResumidoResponse::de);
    }

    @GetMapping("/api/v1/projetos/areas")
    List<String> areas() {
        return consultar.areas();
    }

    @PostMapping("/api/v1/projetos")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, UUID> publicar(@RequestBody ProjetoRequest request, Authentication autenticado) {
        UUID id = manter.publicar(idDaSessao(autenticado), new Projetos.Novo(request.titulo(), request.descricao(),
                request.modalidade(), request.area(), request.orientadorNome(), request.vagas(),
                request.inscricoesAte(), request.competencias()));
        return Map.of("id", id);
    }

    @GetMapping("/api/v1/projetos/{id}")
    ProjetoDetalhadoResponse detalhe(@PathVariable String id, Authentication autenticado) {
        return ProjetoDetalhadoResponse.de(consultar.detalhe(idDoProjeto(id), idDaSessao(autenticado)));
    }

    @PostMapping("/api/v1/projetos/{id}/encerramento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void encerrar(@PathVariable String id, Authentication autenticado) {
        manter.encerrar(idDoProjeto(id), idDaSessao(autenticado));
    }

    @GetMapping("/api/v1/me/projetos")
    List<MeuProjetoResponse> meus(Authentication autenticado) {
        return consultar.doAutor(idDaSessao(autenticado)).stream().map(MeuProjetoResponse::de).toList();
    }

    @PostMapping("/api/v1/projetos/{id}/solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    SolicitacaoResponse solicitar(@PathVariable String id, @RequestBody(required = false) SolicitacaoRequest request,
                                  Authentication autenticado) {
        String mensagem = request == null ? null : request.mensagem();
        return SolicitacaoResponse.de(manter.solicitar(idDoProjeto(id), idDaSessao(autenticado), mensagem));
    }

    @GetMapping("/api/v1/projetos/{id}/solicitacoes")
    List<SolicitacaoRecebidaResponse> solicitacoes(@PathVariable String id, Authentication autenticado) {
        return consultar.solicitacoes(idDoProjeto(id), idDaSessao(autenticado)).stream()
                .map(SolicitacaoRecebidaResponse::de).toList();
    }

    @GetMapping("/api/v1/projetos/{id}/equipe")
    List<MembroResponse> equipe(@PathVariable String id, Authentication autenticado) {
        return consultar.equipe(idDoProjeto(id), idDaSessao(autenticado)).stream().map(MembroResponse::de).toList();
    }

    // Um id que não é UUID é só um projeto que não existe (404), e não um pedido malformado.
    private static UUID idDoProjeto(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new ProjetoNaoEncontrado();
        }
    }

    private static UUID idDaSessao(Authentication autenticado) {
        return UUID.fromString(autenticado.getName());
    }
}
