package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.dominio.StatusConta;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeLogin;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * RF-NUC-06: quem está logado troca a senha informando a atual. A conferência da senha
 * atual passa pelo mesmo limite de tentativas do login: sem isso, uma sessão aberta e
 * esquecida serviria para adivinhar a senha sem freio.
 */
@Service
public class AlterarSenha {

    private final UsuarioRepository usuarios;
    private final LimitadorDeLogin limitador;
    private final PoliticaDeSenha politica;
    private final PasswordEncoder encoder;
    private final SessoesDoUsuario sessoes;
    private final EnvioDeEmailDeSenha envio;
    private final Auditoria auditoria;
    private final TransactionTemplate transacao;

    AlterarSenha(UsuarioRepository usuarios, LimitadorDeLogin limitador, PoliticaDeSenha politica,
                 PasswordEncoder encoder, SessoesDoUsuario sessoes, EnvioDeEmailDeSenha envio,
                 Auditoria auditoria, TransactionTemplate transacao) {
        this.usuarios = usuarios;
        this.limitador = limitador;
        this.politica = politica;
        this.encoder = encoder;
        this.sessoes = sessoes;
        this.envio = envio;
        this.auditoria = auditoria;
        this.transacao = transacao;
    }

    /**
     * Encerra as outras sessões da conta; trocar o identificador da sessão atual fica com
     * quem chama, na requisição.
     *
     * @param sessaoAtual id da sessão que fez o pedido, a única mantida
     * @throws LoginBloqueado       limite de tentativas do login atingido
     * @throws SenhaAtualIncorreta  a senha atual não confere; conta como falha de login
     * @throws SenhaInvalida        nova senha fora da política
     */
    // Sem transação no todo, como no login: os dois hashes são calculados sem segurar uma
    // conexão, e a falha é registrada na transação própria da auditoria.
    public void executar(UUID usuarioId, String senhaAtual, String novaSenha, String sessaoAtual,
                         String ipDeOrigem) {
        Usuario conferido = usuarios.findById(usuarioId)
                .filter(usuario -> usuario.getStatus() == StatusConta.ATIVA)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
        // A mesma chave do login: errar aqui ou lá conta junto.
        String identificador = IdentificadorDeLogin.de(conferido.getEmail()).canonico();

        Optional<Duration> espera = limitador.reservar(identificador, ipDeOrigem);
        if (espera.isPresent()) {
            registrarFalha(usuarioId, MotivoDeFalhaNoLogin.BLOQUEIO, ipDeOrigem);
            throw new LoginBloqueado(espera.get());
        }
        if (!encoder.matches(ConferirSenha.senhaConferivel(senhaAtual), conferido.getSenhaHash())) {
            registrarFalha(usuarioId, MotivoDeFalhaNoLogin.CREDENCIAL, ipDeOrigem);
            throw new SenhaAtualIncorreta();
        }
        limitador.confirmarSucesso(identificador, ipDeOrigem);

        politica.validar(novaSenha, conferido.getMatricula(), conferido.getEmail());
        String novoHash = encoder.encode(novaSenha);

        transacao.executeWithoutResult(status -> gravar(conferido, novoHash, sessaoAtual, ipDeOrigem));
    }

    private void gravar(Usuario conferido, String novoHash, String sessaoAtual, String ipDeOrigem) {
        Usuario usuario = usuarios.buscarParaAlterar(conferido.getId())
                .filter(conta -> conta.getStatus() == StatusConta.ATIVA)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
        // A senha mudou entre a conferência e a gravação (outra alteração ou recuperação ao
        // mesmo tempo): a senha atual informada já não é a atual.
        if (!usuario.getSenhaHash().equals(conferido.getSenhaHash())) {
            throw new SenhaAtualIncorreta();
        }

        usuario.trocarSenha(novoHash);
        sessoes.encerrarOutras(usuario.getId(), sessaoAtual);

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.SENHA_ALTERADA)
                .comAtor(usuario.getId())
                .comAlvo(AlvoAuditado.USUARIO, usuario.getId())
                .comOrigemIp(ipDeOrigem));

        var destinatario = usuario.getEmail();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                envio.avisarSenhaAlterada(destinatario);
            }
        });
    }

    private void registrarFalha(UUID usuarioId, MotivoDeFalhaNoLogin motivo, String ipDeOrigem) {
        auditoria.registrarFalha(EventoAuditavel.daAcao(AcaoAuditada.SENHA_ALTERACAO_FALHA)
                .comAtor(usuarioId)
                .comAlvo(AlvoAuditado.USUARIO, usuarioId)
                .comOrigemIp(ipDeOrigem)
                .comDetalhe("motivo", motivo));
    }
}
