package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.infra.LimitadorDeLogin;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Primeira etapa do login (RF-NUC-03): limite de tentativas e senha. Não abre sessão nem
 * conclui o login — isso é {@link ConcluirLogin}. O segundo fator (S3) entra entre as duas.
 */
@Service
public class ConferirSenha {

    // Maior senha aceita pela política, em unidades UTF-16 (até 2 por caractere).
    private static final int MAIOR_SENHA = PoliticaDeSenha.TAMANHO_MAXIMO * 2;

    private final AuthenticationManager autenticador;
    private final LimitadorDeLogin limitador;
    private final Auditoria auditoria;

    ConferirSenha(AuthenticationManager autenticador, LimitadorDeLogin limitador, Auditoria auditoria) {
        this.autenticador = autenticador;
        this.limitador = limitador;
        this.auditoria = auditoria;
    }

    /**
     * @return id do usuário dono da senha
     * @throws LoginBloqueado      limite atingido; a senha nem chega a ser conferida
     * @throws CredencialIncorreta senha errada, conta inexistente ou não ativa
     */
    // Sem transação: o registro de falha usa a própria, e o cálculo do hash não segura uma
    // conexão com o banco.
    public UUID executar(String identificadorInformado, String senhaInformada, String ipDeOrigem) {
        var identificador = IdentificadorDeLogin.de(identificadorInformado);

        // Antes do hash, para que o Argon2 não vire vetor de sobrecarga.
        Optional<Duration> espera = limitador.reservar(identificador.canonico(), ipDeOrigem);
        if (espera.isPresent()) {
            registrarFalha(MotivoDeFalhaNoLogin.BLOQUEIO, ipDeOrigem);
            throw new LoginBloqueado(espera.get());
        }

        try {
            var autenticado = autenticador.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                    identificador.valor(), senhaConferivel(senhaInformada)));
            limitador.confirmarSucesso(identificador.canonico(), ipDeOrigem);
            return UUID.fromString(autenticado.getName());
        } catch (BadCredentialsException e) {
            registrarFalha(MotivoDeFalhaNoLogin.CREDENCIAL, ipDeOrigem);
            throw new CredencialIncorreta();
        } catch (InternalAuthenticationServiceException e) {
            // Falha nossa (ex.: banco fora do ar): não pode sair como credencial incorreta.
            throw new IllegalStateException("Falha ao conferir a senha", e.getCause());
        }
    }

    // Senha que a política nunca aceitaria não é conferida, exista ou não a conta. Também
    // usada na alteração de senha, que confere a senha atual.
    static String senhaConferivel(String senha) {
        return senha == null || senha.length() > MAIOR_SENHA ? "" : senha;
    }

    private void registrarFalha(MotivoDeFalhaNoLogin motivo, String ipDeOrigem) {
        auditoria.registrarFalha(EventoAuditavel.daAcao(AcaoAuditada.LOGIN_FALHA)
                .comOrigemIp(ipDeOrigem)
                .comDetalhe("motivo", motivo));
    }
}
