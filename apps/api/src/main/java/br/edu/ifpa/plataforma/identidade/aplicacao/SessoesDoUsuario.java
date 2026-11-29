package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Sessões abertas de uma conta, encontradas pelo principal, que é o id do usuário. */
@Component
class SessoesDoUsuario {

    private final FindByIndexNameSessionRepository<?> sessoes;

    SessoesDoUsuario(FindByIndexNameSessionRepository<?> sessoes) {
        this.sessoes = sessoes;
    }

    void encerrarTodas(UUID usuarioId) {
        sessoes.findByPrincipalName(usuarioId.toString()).keySet().forEach(sessoes::deleteById);
    }

    void encerrarOutras(UUID usuarioId, String sessaoAtual) {
        sessoes.findByPrincipalName(usuarioId.toString()).keySet().stream()
                .filter(id -> !id.equals(sessaoAtual))
                .forEach(sessoes::deleteById);
    }
}
