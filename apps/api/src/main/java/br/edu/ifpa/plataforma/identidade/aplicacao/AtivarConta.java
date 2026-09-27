package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

/**
 * RF-NUC-01 (conclusão): o aluno apresenta o token recebido por e-mail e define a senha.
 * Só aqui a conta passa a existir. Não abre sessão: o login é um passo separado.
 */
@Service
public class AtivarConta {

    private final CadastroPendenteRepository pendentes;
    private final UsuarioRepository usuarios;
    private final PoliticaDeSenha politica;
    private final PasswordEncoder encoder;
    private final Clock clock;

    AtivarConta(CadastroPendenteRepository pendentes, UsuarioRepository usuarios,
                PoliticaDeSenha politica, PasswordEncoder encoder, Clock clock) {
        this.pendentes = pendentes;
        this.usuarios = usuarios;
        this.politica = politica;
        this.encoder = encoder;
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
        var matricula = new Matricula(pendente.getMatricula());

        politica.validar(senha, matricula.valor());

        // Ativação concorrente de outro link ou link antigo de uma conta já criada.
        if (usuarios.existsByMatriculaOrEmail(matricula.valor(), matricula.emailInstitucional())) {
            pendentes.delete(pendente);
            throw new AtivacaoInvalida();
        }

        usuarios.save(Usuario.alunoAtivo(matricula, encoder.encode(senha), clock.instant()));
        pendentes.delete(pendente);
    }

    private Optional<CadastroPendente> buscarValido(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return pendentes.findByTokenHash(TokenDeVerificacao.hashDe(token))
                .filter(pendente -> !pendente.expirado(clock.instant()));
    }
}
