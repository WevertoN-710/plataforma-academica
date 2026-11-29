package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.compartilhado.PlataformaProperties;
import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * Parte comum aos cadastros de aluno e de servidor, depois das validações de cada um:
 * grava o cadastro pendente, registra o pedido na auditoria e envia o link de ativação
 * depois do commit.
 */
@Component
class PedidoDeCadastro {

    private final CadastroPendenteRepository pendentes;
    private final EnvioDeEmailDeAtivacao envio;
    private final PlataformaProperties plataforma;
    private final Auditoria auditoria;
    private final TransactionTemplate transacao;

    PedidoDeCadastro(CadastroPendenteRepository pendentes, EnvioDeEmailDeAtivacao envio,
                     PlataformaProperties plataforma, Auditoria auditoria, TransactionTemplate transacao) {
        this.pendentes = pendentes;
        this.envio = envio;
        this.plataforma = plataforma;
        this.auditoria = auditoria;
        this.transacao = transacao;
    }

    // Transação própria, e não @Transactional, para tratar a violação do índice único
    // depois do rollback: dentro da transação, ela já estaria marcada para desfazer.
    void registrar(CadastroPendente pendente, TokenDeVerificacao token, String ipDeOrigem) {
        try {
            transacao.executeWithoutResult(status -> {
                // Um novo pedido invalida o link anterior: só o último vale.
                pendentes.removerPorEmail(pendente.getEmail());
                pendentes.saveAndFlush(pendente);

                // Sem ator e sem alvo: quem pede ainda não tem conta, e o evento não pode
                // levar a matrícula nem o e-mail.
                auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.CADASTRO_SOLICITADO)
                        .comOrigemIp(ipDeOrigem)
                        .comDetalhe("tipoConta", pendente.getTipoConta()));

                var destinatario = pendente.getEmail();
                var link = linkDeAtivacao(token);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        envio.enviar(destinatario, link);
                    }
                });
            });
        } catch (DataIntegrityViolationException e) {
            // Outro pedido para o mesmo endereço foi gravado ao mesmo tempo e já vai enviar
            // o link. Este termina como um pedido duplicado: sem erro e sem e-mail (RN-03).
            if (!CadastroPendenteRepository.pedidoDuplicado(e)) {
                throw e;
            }
        }
    }

    // Base vem da configuração, nunca do cabeçalho Host (RNF-SEG-22). O token vai no
    // fragmento para não aparecer em logs de acesso nem no Referer.
    private URI linkDeAtivacao(TokenDeVerificacao token) {
        return UriComponentsBuilder.fromUri(plataforma.urlBaseWeb())
                .path("/cadastro/ativar")
                .fragment("token=" + token.valor())
                .build()
                .toUri();
    }
}
