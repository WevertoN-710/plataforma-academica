package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import br.edu.ifpa.plataforma.identidade.dominio.EmailDeServidor;
import br.edu.ifpa.plataforma.identidade.dominio.TokenDeVerificacao;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeTentativas;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * RF-NUC-02: pedido de cadastro de servidor pelo e-mail institucional digitado.
 * Mesmas garantias do cadastro de aluno (RN-03): o resultado não revela se o e-mail
 * já tem conta. Os limites usam chaves próprias, separadas das do aluno.
 */
@Service
public class CadastrarServidor {

    private final UsuarioRepository usuarios;
    private final LimitadorDeTentativas limitador;
    private final PedidoDeCadastro pedido;
    private final CadastroProperties config;
    private final Clock clock;

    CadastrarServidor(UsuarioRepository usuarios, LimitadorDeTentativas limitador, PedidoDeCadastro pedido,
                      CadastroProperties config, Clock clock) {
        this.usuarios = usuarios;
        this.limitador = limitador;
        this.pedido = pedido;
        this.config = config;
        this.clock = clock;
    }

    public void executar(String emailInformado, String ipDeOrigem) {
        if (!limitador.tentar("cadastro-servidor:ip:" + ipDeOrigem,
                config.limitePorIp(), config.janelaDoLimite())) {
            throw new LimiteDeTentativasExcedido();
        }

        var email = EmailDeServidor.de(emailInformado, config.dominioServidor());
        if (!limitador.tentar("cadastro-servidor:email:" + email.valor(),
                config.limitePorEmail(), config.janelaDoLimite())) {
            return;
        }
        if (usuarios.existsByEmail(email.valor())) {
            return;
        }

        var token = TokenDeVerificacao.gerar();
        pedido.registrar(CadastroPendente.deServidor(email, token.hash(), clock.instant()), token, ipDeOrigem);
    }
}
