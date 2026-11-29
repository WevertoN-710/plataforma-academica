package br.edu.ifpa.plataforma.identidade.dominio;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * E-mail institucional de servidor, digitado pela pessoa. Normalizado em minúsculas
 * (ADR 0023). O domínio aceito vem da configuração (ver {@link #de}) e só vale o domínio
 * exato: subdomínios, inclusive o dos alunos, são recusados.
 *
 * <p>A parte local aceita apenas {@code a-z}, {@code 0-9}, {@code .}, {@code _} e
 * {@code -}. Sem {@code +}, para que aliases não criem contas duplicadas.
 */
public record EmailDeServidor(String valor) {

    private static final Pattern PARTE_LOCAL = Pattern.compile("^[a-z0-9._-]{1,64}$");

    public EmailDeServidor {
        valor = normalizar(valor);
        int arroba = valor.indexOf('@');
        if (arroba < 0 || arroba != valor.lastIndexOf('@')
                || !PARTE_LOCAL.matcher(valor.substring(0, arroba)).matches()) {
            throw new IllegalArgumentException("E-mail em formato inválido");
        }
    }

    public static EmailDeServidor de(String informado, String dominio) {
        if (!valido(informado, dominio)) {
            throw new IllegalArgumentException("E-mail em formato inválido");
        }
        return new EmailDeServidor(informado);
    }

    public static boolean valido(String informado, String dominio) {
        if (informado == null) {
            return false;
        }
        String valor = normalizar(informado);
        int arroba = valor.indexOf('@');
        return arroba >= 0 && arroba == valor.lastIndexOf('@')
                && PARTE_LOCAL.matcher(valor.substring(0, arroba)).matches()
                && valor.substring(arroba + 1).equals(normalizar(dominio));
    }

    public String parteLocal() {
        return valor.substring(0, valor.indexOf('@'));
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
    }
}
