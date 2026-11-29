package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.AlterarSenha;
import br.edu.ifpa.plataforma.identidade.aplicacao.LoginBloqueado;
import br.edu.ifpa.plataforma.identidade.aplicacao.SenhaAtualIncorreta;
import br.edu.ifpa.plataforma.identidade.aplicacao.SenhaInvalida;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class SenhaController {

    private static final MensagemResponse SENHA_ATUAL_INCORRETA = new MensagemResponse("Senha atual incorreta.");
    private static final MensagemResponse MUITAS_TENTATIVAS = new MensagemResponse(
            "Muitas tentativas. Aguarde um pouco e tente novamente.");

    private final AlterarSenha alterarSenha;

    SenhaController(AlterarSenha alterarSenha) {
        this.alterarSenha = alterarSenha;
    }

    @PutMapping("/api/v1/auth/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void alterar(@RequestBody AlteracaoDeSenhaRequest request, Authentication autenticado, HttpServletRequest http) {
        alterarSenha.executar(UUID.fromString(autenticado.getName()), request.senhaAtual(), request.novaSenha(),
                http.getSession().getId(), http.getRemoteAddr());
        // Identificador novo para a sessão que fica: um valor que tenha vazado antes da
        // troca deixa de valer junto com a senha antiga.
        http.changeSessionId();
    }

    @ExceptionHandler(SenhaAtualIncorreta.class)
    ResponseEntity<MensagemResponse> senhaAtualIncorreta() {
        return ResponseEntity.badRequest().body(SENHA_ATUAL_INCORRETA);
    }

    @ExceptionHandler(SenhaInvalida.class)
    ResponseEntity<MensagemResponse> senhaInvalida(SenhaInvalida e) {
        return ResponseEntity.unprocessableContent().body(new MensagemResponse(e.getMessage()));
    }

    @ExceptionHandler(LoginBloqueado.class)
    ResponseEntity<MensagemResponse> bloqueado(LoginBloqueado e) {
        // Arredondado para cima, como no login.
        long segundos = Math.max(1, e.espera().plusMillis(999).toSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(segundos))
                .body(MUITAS_TENTATIVAS);
    }
}
