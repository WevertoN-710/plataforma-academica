package br.edu.ifpa.plataforma.identidade.dominio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Token de uso único enviado por e-mail. O valor só existe em memória e na mensagem;
 * o banco guarda apenas o hash.
 */
public record TokenDeVerificacao(String valor, String hash) {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int BYTES_DE_ENTROPIA = 32;

    public static TokenDeVerificacao gerar() {
        byte[] bytes = new byte[BYTES_DE_ENTROPIA];
        ALEATORIO.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new TokenDeVerificacao(valor, hashDe(valor));
    }

    public static String hashDe(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(valor.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    @Override
    public String toString() {
        return "TokenDeVerificacao[***]";
    }
}
