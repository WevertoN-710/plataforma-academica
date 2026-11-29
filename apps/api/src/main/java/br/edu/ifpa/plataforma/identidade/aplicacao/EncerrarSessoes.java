package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** RF-NUC-04: saída da sessão atual e encerramento de todas as sessões do usuário. */
@Service
public class EncerrarSessoes {

    private final SessoesDoUsuario sessoes;
    private final Auditoria auditoria;

    EncerrarSessoes(SessoesDoUsuario sessoes, Auditoria auditoria) {
        this.sessoes = sessoes;
        this.auditoria = auditoria;
    }

    /** A sessão em si é invalidada por quem chama, na requisição. */
    @Transactional
    public void registrarLogout(UUID usuarioId) {
        registrar(AcaoAuditada.LOGOUT, usuarioId);
    }

    @Transactional
    public void todas(UUID usuarioId) {
        registrar(AcaoAuditada.SESSOES_ENCERRADAS, usuarioId);
        sessoes.encerrarTodas(usuarioId);
    }

    private void registrar(AcaoAuditada acao, UUID usuarioId) {
        auditoria.registrarSucesso(EventoAuditavel.daAcao(acao)
                .comAtor(usuarioId)
                .comAlvo(AlvoAuditado.USUARIO, usuarioId));
    }
}
