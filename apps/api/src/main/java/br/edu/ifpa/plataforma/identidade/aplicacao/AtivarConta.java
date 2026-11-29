package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.EmailDeServidor;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.PapelUsuario;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import br.edu.ifpa.plataforma.identidade.infra.PapelUsuarioRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

/**
 * RF-NUC-01 e RF-NUC-02 (conclusão): quem pediu o cadastro apresenta o token recebido
 * por e-mail e define a senha. Só aqui a conta passa a existir, para aluno e servidor.
 * Não abre sessão: o login é um passo separado.
 */
@Service
public class AtivarConta {

    private final CadastroPendenteRepository pendentes;
    private final UsuarioRepository usuarios;
    private final PapelUsuarioRepository papeis;
    private final PoliticaDeSenha politica;
    private final PasswordEncoder encoder;
    private final Auditoria auditoria;
    private final Clock clock;

    AtivarConta(CadastroPendenteRepository pendentes, UsuarioRepository usuarios, PapelUsuarioRepository papeis,
                PoliticaDeSenha politica, PasswordEncoder encoder, Auditoria auditoria, Clock clock) {
        this.pendentes = pendentes;
        this.usuarios = usuarios;
        this.papeis = papeis;
        this.politica = politica;
        this.encoder = encoder;
        this.auditoria = auditoria;
        this.clock = clock;
    }

    /**
     * @throws AtivacaoInvalida token inexistente, expirado ou de conta que já existe
     * @throws SenhaInvalida    senha fora da política; o token continua valendo
     */
    // Sem rollback em AtivacaoInvalida: o cadastro pendente apagado no conflito com uma
    // conta existente precisa ser efetivado mesmo com a resposta de erro.
    @Transactional(noRollbackFor = AtivacaoInvalida.class)
    public void executar(String token, String senha) {
        CadastroPendente pendente = buscarValido(token).orElseThrow(AtivacaoInvalida::new);

        politica.validar(senha, pendente.getMatricula(), pendente.getEmail());

        // Ativação concorrente de outro link ou link antigo de uma conta já criada.
        if (contaJaExiste(pendente)) {
            pendentes.delete(pendente);
            throw new AtivacaoInvalida();
        }

        String senhaHash = encoder.encode(senha);
        Usuario usuario = switch (pendente.getTipoConta()) {
            case ALUNO -> usuarios.save(Usuario.alunoAtivo(
                    new Matricula(pendente.getMatricula()), senhaHash, clock.instant()));
            case SERVIDOR -> {
                var servidor = usuarios.save(Usuario.servidorAtivo(
                        new EmailDeServidor(pendente.getEmail()), senhaHash, clock.instant()));
                papeis.save(PapelUsuario.servidorNaAtivacao(servidor.getId(), clock.instant()));
                yield servidor;
            }
        };
        pendentes.delete(pendente);

        auditoria.registrarSucesso(EventoAuditavel.daAcao(AcaoAuditada.CONTA_ATIVADA)
                .comAtor(usuario.getId())
                .comAlvo(AlvoAuditado.USUARIO, usuario.getId()));
    }

    private boolean contaJaExiste(CadastroPendente pendente) {
        return switch (pendente.getTipoConta()) {
            case ALUNO -> usuarios.existsByMatriculaOrEmail(pendente.getMatricula(), pendente.getEmail());
            case SERVIDOR -> usuarios.existsByEmail(pendente.getEmail());
        };
    }

    private Optional<CadastroPendente> buscarValido(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return pendentes.findByTokenHash(TokenDeVerificacao.hashDe(token))
                .filter(pendente -> !pendente.expirado(clock.instant()));
    }
}
