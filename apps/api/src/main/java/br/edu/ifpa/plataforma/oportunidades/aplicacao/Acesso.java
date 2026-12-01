package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.identidade.Contas;
import br.edu.ifpa.plataforma.identidade.ResumoDaConta;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Conferência do tipo de conta. O papel (aluno ou servidor) responde 403 quando não
 * confere, porque a rota em si é proibida para aquele tipo de conta; a propriedade de um
 * recurso, conferida nos casos de uso, responde 404.
 */
@Component
class Acesso {

    private final Contas contas;

    Acesso(Contas contas) {
        this.contas = contas;
    }

    // Conta suspensa com a sessão ainda aberta: 401, como no GET /me.
    ResumoDaConta contaAtiva(UUID usuarioId) {
        return contas.ativa(usuarioId)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
    }

    ResumoDaConta exigirAluno(UUID usuarioId) {
        ResumoDaConta conta = contaAtiva(usuarioId);
        if (!conta.aluno()) {
            throw new AccessDeniedException("Só alunos");
        }
        return conta;
    }

    ResumoDaConta exigirServidor(UUID usuarioId) {
        ResumoDaConta conta = contaAtiva(usuarioId);
        if (conta.aluno()) {
            throw new AccessDeniedException("Só servidores");
        }
        return conta;
    }
}
