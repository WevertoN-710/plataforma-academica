package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeTentativas;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Year;

/**
 * RF-NUC-01: pedido de cadastro de aluno pela matrícula.
 * Quem chama nunca sabe o que aconteceu (RN-03): conta existente, limite por
 * matrícula atingido, pedido duplicado e cadastro novo terminam do mesmo jeito.
 */
@Service
public class CadastrarAluno {

    private final UsuarioRepository usuarios;
    private final LimitadorDeTentativas limitador;
    private final PedidoDeCadastro pedido;
    private final CadastroProperties config;
    private final Clock clock;

    CadastrarAluno(UsuarioRepository usuarios, LimitadorDeTentativas limitador, PedidoDeCadastro pedido,
                   CadastroProperties config, Clock clock) {
        this.usuarios = usuarios;
        this.limitador = limitador;
        this.pedido = pedido;
        this.config = config;
        this.clock = clock;
    }

    public void executar(String matriculaInformada, String ipDeOrigem) {
        if (!limitador.tentar("cadastro-aluno:ip:" + ipDeOrigem,
                config.limitePorIp(), config.janelaDoLimite())) {
            throw new LimiteDeTentativasExcedido();
        }

        var matricula = Matricula.de(matriculaInformada, config.padraoDaMatricula(), Year.now(clock));
        if (!limitador.tentar("cadastro-aluno:matricula:" + matricula.valor(),
                config.limitePorMatricula(), config.janelaDoLimite())) {
            return;
        }
        if (usuarios.existsByMatriculaOrEmail(matricula.valor(), matricula.emailInstitucional())) {
            return;
        }

        var token = TokenDeVerificacao.gerar();
        pedido.registrar(CadastroPendente.deAluno(matricula, token.hash(), clock.instant()), token, ipDeOrigem);
    }
}
