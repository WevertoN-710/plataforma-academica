package br.edu.ifpa.plataforma.oportunidades.web;

import br.edu.ifpa.plataforma.oportunidades.ConflitoNaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.SolicitacaoNaoEncontrada;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Respostas de erro das exceções do módulo, em Problem Details. Vale para qualquer
 * controller, porque os módulos de cada tipo de oportunidade (como pesquisa) recebem
 * estas exceções da API pública do módulo.
 */
@RestControllerAdvice
class ErrosDeOportunidades {

    @ExceptionHandler(OportunidadeInvalida.class)
    ProblemDetail invalida(OportunidadeInvalida e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    @ExceptionHandler(ConflitoNaOportunidade.class)
    ProblemDetail conflito(ConflitoNaOportunidade e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(OportunidadeNaoEncontrada.class)
    ProblemDetail oportunidadeNaoEncontrada() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Não encontrado.");
    }

    @ExceptionHandler(SolicitacaoNaoEncontrada.class)
    ProblemDetail solicitacaoNaoEncontrada() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Solicitação não encontrada.");
    }
}
