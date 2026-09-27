package br.edu.ifpa.plataforma.identidade.aplicacao;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Regras para qualquer senha definida na plataforma (ativação, cadastro de servidor,
 * recuperação): tamanho, lista de senhas comuns, matrícula e e-mail. Sem regras de
 * composição.
 *
 * <p>As mensagens dizem qual regra falhou. Não há o que revelar: quem define a senha já
 * provou a posse do e-mail ou está autenticado.
 */
@Component
public class PoliticaDeSenha {

    public static final int TAMANHO_MINIMO = 12;
    public static final int TAMANHO_MAXIMO = 128;

    private static final String LISTA_DE_SENHAS_COMUNS = "seguranca/senhas-comuns.txt";
    private static final Pattern SEPARADORES_DO_EMAIL = Pattern.compile("[._-]");
    private static final int TAMANHO_MINIMO_DO_PEDACO = 4;

    private final Set<String> senhasComuns;

    PoliticaDeSenha() {
        this.senhasComuns = carregarSenhasComuns();
    }

    /**
     * @param matricula matrícula do dono da conta, ou {@code null} se ele não tiver uma
     * @param email     e-mail do dono da conta, ou {@code null}; a senha não pode conter
     *                  nenhum pedaço de 4 ou mais caracteres da parte antes do {@code @},
     *                  dividida em {@code .}, {@code _} e {@code -}
     * @throws SenhaInvalida com o motivo, na primeira regra que falhar
     */
    public void validar(String senha, String matricula, String email) {
        int tamanho = senha == null ? 0 : senha.codePointCount(0, senha.length());
        if (tamanho < TAMANHO_MINIMO || tamanho > TAMANHO_MAXIMO) {
            throw new SenhaInvalida("A senha deve ter entre %d e %d caracteres."
                    .formatted(TAMANHO_MINIMO, TAMANHO_MAXIMO));
        }
        String emMinusculas = senha.toLowerCase(Locale.ROOT);
        if (senhasComuns.contains(emMinusculas)) {
            throw new SenhaInvalida("Essa senha está entre as mais usadas e é fácil de adivinhar. "
                    + "Escolha outra.");
        }
        if (matricula != null && !matricula.isBlank()
                && emMinusculas.contains(matricula.toLowerCase(Locale.ROOT))) {
            throw new SenhaInvalida("A senha não pode conter a sua matrícula.");
        }
        for (String pedaco : pedacosDoEmail(email)) {
            if (emMinusculas.contains(pedaco)) {
                throw new SenhaInvalida("A senha não pode conter partes do seu e-mail, como \"%s\"."
                        .formatted(pedaco));
            }
        }
    }

    // Parte antes do @, dividida em ".", "_" e "-". Pedaços curtos ficam de fora: em
    // e-mails de setor como "dg" ou "ti", eles recusariam senhas demais sem proteger nada.
    private static List<String> pedacosDoEmail(String email) {
        if (email == null || email.indexOf('@') < 0) {
            return List.of();
        }
        String parteLocal = email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT);
        return Arrays.stream(SEPARADORES_DO_EMAIL.split(parteLocal))
                .filter(pedaco -> pedaco.length() >= TAMANHO_MINIMO_DO_PEDACO)
                .toList();
    }

    // Carregada uma única vez, na criação do bean. Arquivo ausente impede a subida.
    private static Set<String> carregarSenhasComuns() {
        var recurso = new ClassPathResource(LISTA_DE_SENHAS_COMUNS);
        try (var leitor = new BufferedReader(
                new InputStreamReader(recurso.getInputStream(), StandardCharsets.UTF_8))) {
            return leitor.lines()
                    .filter(linha -> !linha.isBlank() && !linha.startsWith("#"))
                    .map(linha -> linha.toLowerCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException("Lista de senhas comuns indisponível: " + LISTA_DE_SENHAS_COMUNS, e);
        }
    }
}
