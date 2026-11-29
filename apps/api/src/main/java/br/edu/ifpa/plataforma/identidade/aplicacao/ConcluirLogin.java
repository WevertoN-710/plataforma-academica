package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/**
 * Última etapa do login (RF-NUC-03), com a identidade já provada: registra o acesso e
 * devolve a conta para a abertura da sessão.
 */
@Service
public class ConcluirLogin {

    private final UsuarioRepository usuarios;
    private final ConsultarConta consultarConta;
    private final Auditoria auditoria;
    private final Clock clock;

    ConcluirLogin(UsuarioRepository usuarios, ConsultarConta consultarConta, Auditoria auditoria, Clock clock) {
        this.usuarios = usuarios;
        this.consultarConta = consultarConta;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /** @throws CredencialIncorreta a conta deixou de estar ativa depois de a senha ser conferida */
    @Transactional
    public ContaAtiva executar(UUID usuarioId, String ipDeOrigem) {
        if (usuarios.registrarAcesso(usuarioId, clock.instant()) == 0) {
            throw new CredencialIncorreta();
        }
        ContaAtiva conta = consultarConta.executar(usuarioId).orElseThrow(CredencialIncorreta::new);

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.LOGIN_SUCESSO)
                .comAtor(usuarioId)
                .comAlvo(AlvoAuditado.USUARIO, usuarioId)
                .comOrigemIp(ipDeOrigem));
        return conta;
    }
}
