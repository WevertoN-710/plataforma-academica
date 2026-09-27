package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.PlataformaProperties;
import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.infra.CadastroPendenteRepository;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeTentativas;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Clock;
import java.time.Year;

/**
 * RF-NUC-01: pedido de cadastro de aluno pela matrícula.
 * Quem chama nunca sabe o que aconteceu (RN-03): conta existente, limite por
 * matrícula atingido e cadastro novo terminam do mesmo jeito.
 */
@Service
public class CadastrarAluno {

    private final CadastroPendenteRepository pendentes;
    private final UsuarioRepository usuarios;
    private final LimitadorDeTentativas limitador;
    private final EnvioDeEmailDeAtivacao envio;
    private final CadastroProperties config;
    private final PlataformaProperties plataforma;
    private final Clock clock;

    CadastrarAluno(CadastroPendenteRepository pendentes, UsuarioRepository usuarios,
                   LimitadorDeTentativas limitador, EnvioDeEmailDeAtivacao envio,
                   CadastroProperties config, PlataformaProperties plataforma, Clock clock) {
        this.pendentes = pendentes;
        this.usuarios = usuarios;
        this.limitador = limitador;
        this.envio = envio;
        this.config = config;
        this.plataforma = plataforma;
        this.clock = clock;
    }

    @Transactional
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

        // Um novo pedido invalida o link anterior: só o último vale.
        pendentes.removerPorMatricula(matricula.valor());
        var token = TokenDeVerificacao.gerar();
        pendentes.save(CadastroPendente.deAluno(matricula, token.hash(), clock.instant()));

        var destinatario = matricula.emailInstitucional();
        var link = linkDeAtivacao(token);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                envio.enviar(destinatario, link);
            }
        });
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
