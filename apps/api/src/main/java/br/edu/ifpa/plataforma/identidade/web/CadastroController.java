package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.CadastrarAluno;
import br.edu.ifpa.plataforma.identidade.aplicacao.LimiteDeTentativasExcedido;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/cadastro")
class CadastroController {

    private static final MensagemResponse PEDIDO_RECEBIDO = new MensagemResponse(
            "Se a matrícula puder ser cadastrada, enviaremos um link de ativação "
                    + "para o e-mail institucional.");
    private static final MensagemResponse MUITAS_TENTATIVAS = new MensagemResponse(
            "Muitas tentativas. Aguarde um pouco e tente novamente.");

    private final CadastrarAluno cadastrarAluno;

    CadastroController(CadastrarAluno cadastrarAluno) {
        this.cadastrarAluno = cadastrarAluno;
    }

    @PostMapping("/aluno")
    ResponseEntity<MensagemResponse> cadastrarAluno(@Valid @RequestBody CadastroAlunoRequest request,
                                                    HttpServletRequest http) {
        cadastrarAluno.executar(request.matricula(), http.getRemoteAddr());
        return ResponseEntity.accepted().body(PEDIDO_RECEBIDO);
    }

    @ExceptionHandler(LimiteDeTentativasExcedido.class)
    ResponseEntity<MensagemResponse> limiteExcedido() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(MUITAS_TENTATIVAS);
    }
}
