package br.edu.ifpa.plataforma.identidade.dominio;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * O que a pessoa digita para entrar: só dígitos é matrícula, com {@code @} é e-mail.
 * Qualquer outra coisa é {@link Tipo#INVALIDO} e nunca corresponde a uma conta, mas segue o
 * mesmo caminho das demais. Normalizado em minúsculas (ADR 0023).
 */
public record IdentificadorDeLogin(Tipo tipo, String valor) {

    public enum Tipo { MATRICULA, EMAIL, INVALIDO }

    private static final Pattern MATRICULA = Pattern.compile("^[0-9]{1,30}$");
    private static final Pattern EMAIL = Pattern.compile("^[a-z0-9._-]{1,64}@[a-z0-9.-]{1,189}$");

    public static IdentificadorDeLogin de(String informado) {
        String valor = informado == null ? "" : informado.strip().toLowerCase(Locale.ROOT);
        if (MATRICULA.matcher(valor).matches()) {
            return new IdentificadorDeLogin(Tipo.MATRICULA, valor);
        }
        if (EMAIL.matcher(valor).matches()) {
            return new IdentificadorDeLogin(Tipo.EMAIL, valor);
        }
        return new IdentificadorDeLogin(Tipo.INVALIDO, valor);
    }

    /**
     * Valor único por conta, para contar tentativas: a matrícula e o e-mail institucional do
     * mesmo aluno valem como um só, sem precisar saber se a conta existe.
     */
    public String canonico() {
        return tipo == Tipo.MATRICULA ? new Matricula(valor).emailInstitucional() : valor;
    }

    @Override
    public String toString() {
        return "IdentificadorDeLogin[" + tipo + ", ***]";
    }
}
