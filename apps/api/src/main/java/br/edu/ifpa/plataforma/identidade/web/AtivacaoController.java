package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.AtivacaoInvalida;
import br.edu.ifpa.plataforma.identidade.aplicacao.AtivarConta;
import br.edu.ifpa.plataforma.identidade.aplicacao.SenhaInvalida;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/ativacao")
class AtivacaoController {

    private static final MensagemResponse CONTA_ATIVADA = new MensagemResponse(
            "Conta ativada. Entre com sua matrícula e a senha que você definiu.");
    private static final MensagemResponse LINK_INVALIDO = new MensagemResponse(
            "Link de ativação inválido ou expirado.");

    private final AtivarConta ativarConta;

    AtivacaoController(AtivarConta ativarConta) {
        this.ativarConta = ativarConta;
    }

    @PostMapping
    ResponseEntity<MensagemResponse> ativar(@RequestBody AtivacaoRequest request) {
        ativarConta.executar(request.token(), request.senha());
        return ResponseEntity.status(HttpStatus.CREATED).body(CONTA_ATIVADA);
    }

    @ExceptionHandler(AtivacaoInvalida.class)
    ResponseEntity<MensagemResponse> ativacaoInvalida() {
        return ResponseEntity.badRequest().body(LINK_INVALIDO);
    }

    @ExceptionHandler(SenhaInvalida.class)
    ResponseEntity<MensagemResponse> senhaInvalida(SenhaInvalida e) {
        return ResponseEntity.unprocessableContent().body(new MensagemResponse(e.getMessage()));
    }
}
