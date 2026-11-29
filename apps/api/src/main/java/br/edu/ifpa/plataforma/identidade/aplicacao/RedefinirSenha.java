package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.dominio.StatusConta;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDoUsuario;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeLogin;
import br.edu.ifpa.plataforma.identidade.infra.TokenDoUsuarioRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * RF-NUC-05 (conclusão): quem recebeu o link define uma senha nova. Todas as sessões da
 * conta são encerradas, inclusive as de quem eventualmente conhecia a senha antiga.
 */
@Service
public class RedefinirSenha {

    private final TokenDoUsuarioRepository tokens;
    private final UsuarioRepository usuarios;
    private final PoliticaDeSenha politica;
    private final PasswordEncoder encoder;
    private final SessoesDoUsuario sessoes;
    private final LimitadorDeLogin limitador;
    private final EnvioDeEmailDeSenha envio;
    private final Auditoria auditoria;
    private final Clock clock;

    RedefinirSenha(TokenDoUsuarioRepository tokens, UsuarioRepository usuarios, PoliticaDeSenha politica,
                   PasswordEncoder encoder, SessoesDoUsuario sessoes, LimitadorDeLogin limitador,
                   EnvioDeEmailDeSenha envio, Auditoria auditoria, Clock clock) {
        this.tokens = tokens;
        this.usuarios = usuarios;
        this.politica = politica;
        this.encoder = encoder;
        this.sessoes = sessoes;
        this.limitador = limitador;
        this.envio = envio;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /**
     * @throws RecuperacaoInvalida token inexistente, expirado, já usado ou de conta não ativa
     * @throws SenhaInvalida       senha fora da política; o token continua valendo
     */
    @Transactional
    public void executar(String token, String novaSenha, String ipDeOrigem) {
        TokenDoUsuario recuperacao = buscarValido(token).orElseThrow(RecuperacaoInvalida::new);
        Usuario usuario = usuarios.findById(recuperacao.getUsuarioId())
                .filter(conta -> conta.getStatus() == StatusConta.ATIVA)
                .orElseThrow(RecuperacaoInvalida::new);

        politica.validar(novaSenha, usuario.getMatricula(), usuario.getEmail());

        usuario.trocarSenha(encoder.encode(novaSenha));
        recuperacao.usar(clock.instant());
        sessoes.encerrarTodas(usuario.getId());

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.SENHA_REDEFINIDA)
                .comAtor(usuario.getId())
                .comAlvo(AlvoAuditado.USUARIO, usuario.getId())
                .comOrigemIp(ipDeOrigem));

        var destinatario = usuario.getEmail();
        var identificadores = identificadoresDoLogin(usuario);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // Só com a senha nova gravada: quem provou a posse do e-mail volta a poder
                // entrar mesmo que outra pessoa tenha bloqueado o login (ADR 0026). O limite
                // por IP continua como estava.
                identificadores.forEach(limitador::liberarIdentificador);
                envio.avisarSenhaAlterada(destinatario);
            }
        });
    }

    // As formas canônicas da matrícula e do e-mail, que o limitador do login usa como chave.
    private static List<String> identificadoresDoLogin(Usuario usuario) {
        return Stream.of(usuario.getMatricula(), usuario.getEmail())
                .filter(Objects::nonNull)
                .map(valor -> IdentificadorDeLogin.de(valor).canonico())
                .distinct()
                .toList();
    }

    private Optional<TokenDoUsuario> buscarValido(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return tokens.findByTokenHash(TokenDeVerificacao.hashDe(token))
                .filter(encontrado -> encontrado.getFinalidade() == TokenDoUsuario.Finalidade.RECUPERACAO)
                .filter(encontrado -> encontrado.valido(clock.instant()));
    }
}
