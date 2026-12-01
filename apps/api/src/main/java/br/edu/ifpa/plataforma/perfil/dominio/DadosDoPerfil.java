package br.edu.ifpa.plataforma.perfil.dominio;

import java.util.UUID;

/**
 * Campos editáveis do perfil, já conferidos: textos sem os espaços das pontas, e campos
 * opcionais em branco viram nulo. Os textos são guardados como chegam, sem remover nem
 * transformar HTML: quem exibe trata tudo como texto puro.
 */
public record DadosDoPerfil(String nomeExibicao, UUID cursoId, String periodo, String apresentacao) {

    public static final int NOME_MINIMO = 2;
    public static final int NOME_MAXIMO = 80;
    public static final int PERIODO_MAXIMO = 30;
    public static final int APRESENTACAO_MAXIMA = 500;

    /**
     * @param aluno aluno precisa informar o curso; servidor não informa
     * @throws PerfilInvalido se algum campo estiver fora das regras
     */
    public static DadosDoPerfil conferir(String nomeExibicao, UUID cursoId, String periodo, String apresentacao,
                                         boolean aluno) {
        String nome = aparar(nomeExibicao);
        if (nome == null || tamanho(nome) < NOME_MINIMO || tamanho(nome) > NOME_MAXIMO) {
            throw new PerfilInvalido("O nome deve ter de %d a %d caracteres.".formatted(NOME_MINIMO, NOME_MAXIMO));
        }
        exigirLinhaUnica(nome, "O nome");

        if (aluno && cursoId == null) {
            throw new PerfilInvalido("Informe o seu curso.");
        }
        if (!aluno && cursoId != null) {
            throw new PerfilInvalido("Conta de servidor não informa curso.");
        }

        String periodoAparado = aparar(periodo);
        if (periodoAparado != null) {
            if (tamanho(periodoAparado) > PERIODO_MAXIMO) {
                throw new PerfilInvalido("O período deve ter no máximo %d caracteres.".formatted(PERIODO_MAXIMO));
            }
            exigirLinhaUnica(periodoAparado, "O período");
        }

        String apresentacaoAparada = aparar(apresentacao);
        if (apresentacaoAparada != null) {
            if (tamanho(apresentacaoAparada) > APRESENTACAO_MAXIMA) {
                throw new PerfilInvalido(
                        "A apresentação deve ter no máximo %d caracteres.".formatted(APRESENTACAO_MAXIMA));
            }
            // Quebras de linha e tabulação são permitidas; os demais controles, não.
            if (apresentacaoAparada.codePoints()
                    .anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t')) {
                throw new PerfilInvalido("A apresentação contém caracteres não permitidos.");
            }
        }

        return new DadosDoPerfil(nome, cursoId, periodoAparado, apresentacaoAparada);
    }

    private static String aparar(String texto) {
        if (texto == null) {
            return null;
        }
        String aparado = texto.strip();
        return aparado.isEmpty() ? null : aparado;
    }

    // Em caracteres, como o VARCHAR do PostgreSQL, e não em unidades UTF-16.
    private static int tamanho(String texto) {
        return texto.codePointCount(0, texto.length());
    }

    // Caracteres de controle (inclusive o nulo, que o PostgreSQL recusa) e quebras de linha.
    private static void exigirLinhaUnica(String texto, String campo) {
        if (texto.codePoints().anyMatch(Character::isISOControl)) {
            throw new PerfilInvalido(campo + " contém caracteres não permitidos.");
        }
    }
}
