package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.CadastroProperties;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Clock;
import java.time.Year;
import java.util.regex.Pattern;

// Instanciado pelo Spring, que injeta a configuração e o relógio.
class MatriculaValidaValidator implements ConstraintValidator<MatriculaValida, String> {

    private final Pattern formato;
    private final Clock clock;

    MatriculaValidaValidator(CadastroProperties config, Clock clock) {
        this.formato = config.padraoDaMatricula();
        this.clock = clock;
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || Matricula.valida(valor, formato, Year.now(clock));
    }
}
