package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.pesquisa.aplicacao.ProjetoNaoEncontrado;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Respostas de erro das rotas do módulo, em Problem Details. As exceções do módulo
 * oportunidades (422, 409 e 404) são tratadas pelo próprio módulo.
 */
@RestControllerAdvice(basePackageClasses = ErrosDePesquisa.class)
class ErrosDePesquisa {

    @ExceptionHandler(ProjetoNaoEncontrado.class)
    ProblemDetail naoEncontrado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Projeto não encontrado.");
    }
}
