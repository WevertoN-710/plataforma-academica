package br.edu.ifpa.plataforma.identidade.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Matrícula no formato de {@code plataforma.identidade.cadastro.formato-matricula}. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MatriculaValidaValidator.class)
@interface MatriculaValida {

    String message() default "matrícula em formato inválido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
