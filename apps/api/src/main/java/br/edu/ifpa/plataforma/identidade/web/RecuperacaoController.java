package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.LimiteDeTentativasExcedido;
import br.edu.ifpa.plataforma.identidade.aplicacao.RecuperacaoInvalida;
import br.edu.ifpa.plataforma.identidade.aplicacao.RedefinirSenha;
import br.edu.ifpa.plataforma.identidade.aplicacao.SenhaInvalida;
import br.edu.ifpa.plataforma.identidade.aplicacao.SolicitarRecuperacao;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/recuperacao")
class RecuperacaoController {

    private static final MensagemResponse PEDIDO_RECEBIDO = new MensagemResponse(
            "Se houver uma conta ativa com esse identificador, enviaremos um link de recuperação "
                    + "para o e-mail dela.");
    private static final MensagemResponse LINK_INVALIDO = new MensagemResponse(
            "Link de recuperação inválido ou expirado.");
    private static final MensagemResponse MUITAS_TENTATIVAS = new MensagemResponse(
            "Muitas tentativas. Aguarde um pouco e tente novamente.");

    private final SolicitarRecuperacao solicitar;
    private final RedefinirSenha redefinir;

    RecuperacaoController(SolicitarRecuperacao solicitar, RedefinirSenha redefinir) {
        this.solicitar = solicitar;
        this.redefinir = redefinir;
    }

    @PostMapping
    ResponseEntity<MensagemResponse> solicitar(@RequestBody SolicitacaoDeRecuperacaoRequest request,
                                               HttpServletRequest http) {
        solicitar.executar(request.identificador(), http.getRemoteAddr());
        return ResponseEntity.accepted().body(PEDIDO_RECEBIDO);
    }

    @PostMapping("/confirmacao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmar(@RequestBody ConfirmacaoDeRecuperacaoRequest request, HttpServletRequest http) {
        redefinir.executar(request.token(), request.novaSenha(), http.getRemoteAddr());
    }

    @ExceptionHandler(RecuperacaoInvalida.class)
    ResponseEntity<MensagemResponse> recuperacaoInvalida() {
        return ResponseEntity.badRequest().body(LINK_INVALIDO);
    }

    @ExceptionHandler(SenhaInvalida.class)
    ResponseEntity<MensagemResponse> senhaInvalida(SenhaInvalida e) {
        return ResponseEntity.unprocessableContent().body(new MensagemResponse(e.getMessage()));
    }

    @ExceptionHandler(LimiteDeTentativasExcedido.class)
    ResponseEntity<MensagemResponse> limiteExcedido() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(MUITAS_TENTATIVAS);
    }
}
