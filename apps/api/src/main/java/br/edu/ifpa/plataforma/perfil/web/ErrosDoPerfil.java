package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.aplicacao.PerfilNaoEncontrado;
import br.edu.ifpa.plataforma.perfil.dominio.PerfilInvalido;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Respostas de erro das rotas do módulo, em Problem Details. */
@RestControllerAdvice(basePackageClasses = ErrosDoPerfil.class)
class ErrosDoPerfil {

    @ExceptionHandler(PerfilInvalido.class)
    ProblemDetail invalido(PerfilInvalido e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    @ExceptionHandler(PerfilNaoEncontrado.class)
    ProblemDetail naoEncontrado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Perfil não encontrado.");
    }

    // O mesmo perfil salvo ao mesmo tempo em duas abas: a segunda gravação é recusada.
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concorrencia() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "O perfil foi alterado em outra janela. Recarregue a página e tente novamente.");
    }
}
