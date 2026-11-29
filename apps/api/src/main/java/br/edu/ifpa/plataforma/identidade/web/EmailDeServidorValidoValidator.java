package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.CadastroProperties;
import br.edu.ifpa.plataforma.identidade.dominio.EmailDeServidor;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// Instanciado pelo Spring, que injeta a configuração.
class EmailDeServidorValidoValidator implements ConstraintValidator<EmailDeServidorValido, String> {

    private final String dominio;

    EmailDeServidorValidoValidator(CadastroProperties config) {
        this.dominio = config.dominioServidor();
    }

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || EmailDeServidor.valido(valor, dominio);
    }
}
