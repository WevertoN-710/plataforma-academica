package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.compartilhado.PlataformaProperties;
import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.dominio.StatusConta;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDoUsuario;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeTentativas;
import br.edu.ifpa.plataforma.identidade.infra.TokenDoUsuarioRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Clock;

/**
 * RF-NUC-05 (pedido): envia o link de recuperação ao e-mail da conta. Quem chama nunca sabe
 * o que aconteceu (RN-03): conta inexistente, conta não ativa, limite por identificador
 * atingido e envio do link terminam do mesmo jeito.
 */
@Service
public class SolicitarRecuperacao {

    private final UsuarioRepository usuarios;
    private final TokenDoUsuarioRepository tokens;
    private final LimitadorDeTentativas limitador;
    private final EnvioDeEmailDeSenha envio;
    private final RecuperacaoProperties config;
    private final PlataformaProperties plataforma;
    private final Auditoria auditoria;
    private final Clock clock;

    SolicitarRecuperacao(UsuarioRepository usuarios, TokenDoUsuarioRepository tokens, LimitadorDeTentativas limitador,
                         EnvioDeEmailDeSenha envio, RecuperacaoProperties config, PlataformaProperties plataforma,
                         Auditoria auditoria, Clock clock) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.limitador = limitador;
        this.envio = envio;
        this.config = config;
        this.plataforma = plataforma;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /** @throws LimiteDeTentativasExcedido limite por IP atingido */
    @Transactional
    public void executar(String identificadorInformado, String ipDeOrigem) {
        if (!limitador.tentar("recuperacao:ip:" + ipDeOrigem, config.limitePorIp(), config.janelaDoLimite())) {
            throw new LimiteDeTentativasExcedido();
        }

        var identificador = IdentificadorDeLogin.de(identificadorInformado);
        // Texto fora do formato nunca corresponde a uma conta e não ocupa o limitador.
        if (identificador.tipo() == IdentificadorDeLogin.Tipo.INVALIDO) {
            return;
        }
        // Pela forma canônica: a matrícula e o e-mail do mesmo aluno contam juntos.
        if (!limitador.tentar("recuperacao:identificador:" + identificador.canonico(),
                config.limitePorIdentificador(), config.janelaDoLimite())) {
            return;
        }

        var conta = usuarios.buscarPorIdentificador(identificador)
                .filter(usuario -> usuario.getStatus() == StatusConta.ATIVA)
                .flatMap(usuario -> usuarios.buscarParaAlterar(usuario.getId()));
        if (conta.isEmpty()) {
            return;
        }
        emitirLink(conta.get(), ipDeOrigem);
    }

    private void emitirLink(Usuario usuario, String ipDeOrigem) {
        // Só o link mais recente vale.
        tokens.removerDoUsuario(usuario.getId(), TokenDoUsuario.Finalidade.RECUPERACAO);
        var token = TokenDeVerificacao.gerar();
        tokens.save(TokenDoUsuario.deRecuperacao(usuario.getId(), token.hash(), clock.instant()));

        // Sem ator, porque quem pede não está identificado, e sem o identificador digitado.
        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.RECUPERACAO_SOLICITADA)
                .comAlvo(AlvoAuditado.USUARIO, usuario.getId())
                .comOrigemIp(ipDeOrigem));

        var destinatario = usuario.getEmail();
        var link = linkDeRecuperacao(token);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                envio.enviarLinkDeRecuperacao(destinatario, link);
            }
        });
    }

    // Base vem da configuração, nunca do cabeçalho Host (RNF-SEG-22). O token vai no
    // fragmento para não aparecer em logs de acesso nem no Referer.
    private URI linkDeRecuperacao(TokenDeVerificacao token) {
        return UriComponentsBuilder.fromUri(plataforma.urlBaseWeb())
                .path("/recuperar-senha")
                .fragment("token=" + token.valor())
                .build()
                .toUri();
    }
}
