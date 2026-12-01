package br.edu.ifpa.plataforma.oportunidades.web;

import br.edu.ifpa.plataforma.oportunidades.SolicitacaoNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.aplicacao.ManterSolicitacoes;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Rotas de solicitação que não dependem do tipo de oportunidade. Todas exigem sessão
 * (regra geral do SecurityConfig); quem pode agir é conferido nos casos de uso.
 */
@RestController
class SolicitacoesController {

    private final ManterSolicitacoes solicitacoes;

    SolicitacoesController(ManterSolicitacoes solicitacoes) {
        this.solicitacoes = solicitacoes;
    }

    @GetMapping("/api/v1/me/solicitacoes")
    List<MinhaSolicitacaoResponse> minhas(Authentication autenticado) {
        return solicitacoes.minhas(idDaSessao(autenticado)).stream().map(MinhaSolicitacaoResponse::de).toList();
    }

    @DeleteMapping("/api/v1/solicitacoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelar(@PathVariable String id, Authentication autenticado) {
        solicitacoes.cancelar(idDaSolicitacao(id), idDaSessao(autenticado));
    }

    @PostMapping("/api/v1/solicitacoes/{id}/aceite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void aceitar(@PathVariable String id, Authentication autenticado) {
        solicitacoes.aceitar(idDaSolicitacao(id), idDaSessao(autenticado));
    }

    @PostMapping("/api/v1/solicitacoes/{id}/recusa")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recusar(@PathVariable String id, Authentication autenticado) {
        solicitacoes.recusar(idDaSolicitacao(id), idDaSessao(autenticado));
    }

    // Um id que não é UUID é só uma solicitação que não existe (404), e não um pedido malformado.
    private static UUID idDaSolicitacao(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new SolicitacaoNaoEncontrada();
        }
    }

    private static UUID idDaSessao(Authentication autenticado) {
        return UUID.fromString(autenticado.getName());
    }
}
