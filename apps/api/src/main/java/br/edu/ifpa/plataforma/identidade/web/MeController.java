package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.ConsultarConta;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class MeController {

    private final ConsultarConta consultarConta;

    MeController(ConsultarConta consultarConta) {
        this.consultarConta = consultarConta;
    }

    // Conta que deixou de estar ativa com a sessão aberta: 401, como se não houvesse sessão.
    @GetMapping("/api/v1/me")
    MeResponse me(Authentication autenticado) {
        return consultarConta.executar(UUID.fromString(autenticado.getName()))
                .map(MeResponse::de)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Conta não está ativa"));
    }
}
