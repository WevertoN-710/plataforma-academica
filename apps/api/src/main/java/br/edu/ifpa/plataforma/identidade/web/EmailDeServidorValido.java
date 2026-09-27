package br.edu.ifpa.plataforma.identidade.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** E-mail no domínio de {@code plataforma.identidade.cadastro.dominio-servidor}. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmailDeServidorValidoValidator.class)
@interface EmailDeServidorValido {

    String message() default "e-mail institucional em formato inválido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
