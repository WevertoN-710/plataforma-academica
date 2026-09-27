package br.edu.ifpa.plataforma.identidade.dominio;

import java.time.Year;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Matrícula de aluno do IFPA: ano de ingresso (4 dígitos), código do curso (3) e
 * identificação (4 ou 5). Normalizada em minúsculas (ADR 0023). É dela que sai o
 * e-mail institucional.
 *
 * <p>O formato vem da configuração (ver {@link #de}). O construtor só garante que o
 * valor pode virar a parte local de um e-mail sem risco, qualquer que seja o formato
 * configurado.
 */
public record Matricula(String valor) {

    public static final int PRIMEIRO_ANO_DE_INGRESSO = 2000;

    private static final Pattern SEGURO_PARA_EMAIL = Pattern.compile("^[a-z0-9._-]{1,64}$");
    private static final Pattern ANO = Pattern.compile("^[0-9]{4}");
    private static final String DOMINIO_ALUNO = "aluno.ifpa.edu.br";

    public Matricula {
        valor = valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
        if (!SEGURO_PARA_EMAIL.matcher(valor).matches()) {
            throw new IllegalArgumentException("Matrícula em formato inválido");
        }
    }

    public static Matricula de(String informada, Pattern formato, Year anoAtual) {
        if (!valida(informada, formato, anoAtual)) {
            throw new IllegalArgumentException("Matrícula em formato inválido");
        }
        return new Matricula(informada);
    }

    /** Formato configurado e ano de ingresso entre 2000 e o ano seguinte ao atual. */
    public static boolean valida(String informada, Pattern formato, Year anoAtual) {
        if (informada == null) {
            return false;
        }
        String valor = informada.strip();
        if (!formato.matcher(valor).matches() || !ANO.matcher(valor).find()) {
            return false;
        }
        int anoDeIngresso = Integer.parseInt(valor.substring(0, 4));
        return anoDeIngresso >= PRIMEIRO_ANO_DE_INGRESSO && anoDeIngresso <= anoAtual.getValue() + 1;
    }

    public String emailInstitucional() {
        return valor + "@" + DOMINIO_ALUNO;
    }
}
