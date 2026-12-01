package br.edu.ifpa.plataforma.oportunidades.dominio;

import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Regras dos textos digitados, as mesmas do perfil: sem os espaços das pontas, em branco
 * vira nulo, tamanho em caracteres (como o VARCHAR) e sem caracteres de controle. Os
 * textos são guardados como chegam, sem remover HTML: quem exibe trata tudo como texto.
 */
public final class Textos {

    private Textos() {
    }

    public static String aparar(String texto) {
        if (texto == null) {
            return null;
        }
        String aparado = texto.strip();
        return aparado.isEmpty() ? null : aparado;
    }

    public static int tamanho(String texto) {
        return texto.codePointCount(0, texto.length());
    }

    /** Uma linha: nenhum caractere de controle, nem quebra de linha. */
    public static String linhaUnica(String texto, String campo) {
        if (texto != null && texto.codePoints().anyMatch(Character::isISOControl)) {
            throw new OportunidadeInvalida(campo + " contém caracteres não permitidos.");
        }
        return texto;
    }

    /** Várias linhas: quebras de linha e tabulação são permitidas; os demais controles, não. */
    public static String variasLinhas(String texto, String campo) {
        if (texto != null && texto.codePoints()
                .anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t')) {
            throw new OportunidadeInvalida(campo + " contém caracteres não permitidos.");
        }
        return texto;
    }

    /** Minúsculas e sem acentos, na mesma forma da coluna {@code texto_busca}. */
    public static String normalizarParaBusca(String termo) {
        String semAcentos = Normalizer.normalize(termo.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toLowerCase(Locale.ROOT);
    }
}
