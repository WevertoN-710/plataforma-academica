package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.CompletudeDoPerfil;
import br.edu.ifpa.plataforma.identidade.aplicacao.ConcluirLogin;
import br.edu.ifpa.plataforma.identidade.aplicacao.ConferirSenha;
import br.edu.ifpa.plataforma.identidade.aplicacao.ContaAtiva;
import br.edu.ifpa.plataforma.identidade.aplicacao.CredencialIncorreta;
import br.edu.ifpa.plataforma.identidade.aplicacao.EncerrarSessoes;
import br.edu.ifpa.plataforma.identidade.aplicacao.LoginBloqueado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
class SessaoController {

    private static final String CREDENCIAL_INCORRETA = "Matrícula, e-mail ou senha incorretos.";
    private static final String MUITAS_TENTATIVAS = "Muitas tentativas. Aguarde um pouco e tente novamente.";

    private final ConferirSenha conferirSenha;
    private final ConcluirLogin concluirLogin;
    private final EncerrarSessoes encerrarSessoes;
    private final AberturaDeSessao abertura;
    private final CompletudeDoPerfil completude;
    private final SecurityContextLogoutHandler encerramentoDaAtual = new SecurityContextLogoutHandler();

    SessaoController(ConferirSenha conferirSenha, ConcluirLogin concluirLogin, EncerrarSessoes encerrarSessoes,
                     AberturaDeSessao abertura, CompletudeDoPerfil completude) {
        this.conferirSenha = conferirSenha;
        this.concluirLogin = concluirLogin;
        this.encerrarSessoes = encerrarSessoes;
        this.abertura = abertura;
        this.completude = completude;
    }

    @PostMapping("/login")
    MeResponse login(@RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
        UUID usuarioId = conferirSenha.executar(login.identificador(), login.senha(), request.getRemoteAddr());
        // O segundo fator (S3) entra aqui: sem ele, o login não é concluído e não há sessão.
        ContaAtiva conta = concluirLogin.executar(usuarioId, request.getRemoteAddr());
        abertura.abrir(conta, request, response);
        return MeResponse.de(conta, completude.perfilCompleto(conta.id()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(Authentication autenticado, HttpServletRequest request, HttpServletResponse response) {
        encerrarSessoes.registrarLogout(UUID.fromString(autenticado.getName()));
        encerramentoDaAtual.logout(request, response, autenticado);
    }

    @PostMapping("/sessoes/encerramento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void encerrarTodas(Authentication autenticado, HttpServletRequest request, HttpServletResponse response) {
        encerrarSessoes.todas(UUID.fromString(autenticado.getName()));
        encerramentoDaAtual.logout(request, response, autenticado);
    }

    @ExceptionHandler(CredencialIncorreta.class)
    ProblemDetail credencialIncorreta() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, CREDENCIAL_INCORRETA);
    }

    @ExceptionHandler(LoginBloqueado.class)
    ResponseEntity<ProblemDetail> loginBloqueado(LoginBloqueado e) {
        // Arredondado para cima: quem esperar o que foi dito nunca encontra o bloqueio ainda ativo.
        long segundos = Math.max(1, e.espera().plusMillis(999).toSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(segundos))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, MUITAS_TENTATIVAS));
    }
}
