package br.edu.ifpa.plataforma.demonstracao.aplicacao;

import java.util.List;

/**
 * Dados fictícios da demonstração do SIEPEX. E-mails ({@code demo.*}) e matrículas
 * ({@code 2024<curso>900xx}) são obviamente fictícios; os nomes foram inventados e não se
 * referem a nenhuma pessoa real.
 *
 * <p>As competências foram escolhidas para que o feed mostre compatibilidades bem
 * diferentes. A aluna Luana Cardoso não tem solicitações: é a conta para solicitar ao vivo.
 */
final class DadosDeDemonstracao {

    private DadosDeDemonstracao() {
    }

    record Servidor(String chave, String email, String nome, String apresentacao, List<String> competencias) {
    }

    /**
     * @param curso código do curso no catálogo oficial (os 3 dígitos da matrícula)
     * @param numero os 2 últimos dígitos da matrícula
     */
    record Aluno(String chave, String numero, String nome, String curso, String periodo,
                 List<String> competencias) {

        /** Ano de ingresso 2024, o código do curso e 900 seguido do número: {@code 2024 383 90001}. */
        String matricula() {
            return "2024" + curso + "900" + numero;
        }
    }

    /** @param prazo dias a partir de hoje até o fim das inscrições; nulo sem prazo */
    record Projeto(String chave, String autor, String titulo, String descricao, boolean extensao, String area,
                   int vagas, Integer prazo, boolean encerrado, List<String> competencias) {
    }

    enum Desfecho { PENDENTE, ACEITA, RECUSADA }

    record Solicitacao(String aluno, String projeto, String mensagem, Desfecho desfecho) {
    }

    // Códigos do catálogo oficial (V7). Só cursos superiores, como nos dados originais.
    private static final String CIENCIA_DA_COMPUTACAO = "383";
    private static final String CIENCIAS_BIOLOGICAS = "085";
    private static final String ENGENHARIA_SANITARIA = "356";

    static final List<Servidor> SERVIDORES = List.of(
            new Servidor("computacao", "demo.prof.computacao@ifpa.edu.br", "Profa. Helena Vasconcelos",
                    "Docente da área de Computação. Orienta projetos de software e ciência de dados.",
                    List.of("Engenharia de software", "Ciência de dados", "Desenvolvimento mobile", "Python")),
            new Servidor("agrarias", "demo.prof.agrarias@ifpa.edu.br", "Prof. Raimundo Tavares",
                    "Docente de Ciências Agrárias. Trabalha com agricultura familiar e piscicultura.",
                    List.of("Agroecologia", "Manejo de culturas", "Piscicultura", "Extensão comunitária")),
            new Servidor("biologia", "demo.prof.biologia@ifpa.edu.br", "Profa. Iracema Duarte",
                    "Docente de Ciências Biológicas. Estuda os ecossistemas do lago de Tucuruí.",
                    List.of("Ecologia de ecossistemas aquáticos", "Coleta e análise de água", "Botânica",
                            "Educação ambiental")));

    static final List<Aluno> ALUNOS = List.of(
            new Aluno("luana", "01", "Luana Cardoso", CIENCIA_DA_COMPUTACAO, "5º semestre",
                    List.of("Python", "Estatística", "Coleta e análise de água", "Química analítica",
                            "Ecologia de ecossistemas aquáticos")),
            new Aluno("ana", "02", "Ana Beatriz Moraes", CIENCIA_DA_COMPUTACAO, "7º semestre",
                    List.of("Python", "Inteligência artificial", "Ciência de dados", "Estatística", "Banco de dados",
                            "Redação científica")),
            new Aluno("caio", "03", "Caio Lobato", CIENCIA_DA_COMPUTACAO, "3º semestre",
                    List.of("JavaScript", "Desenvolvimento web", "Desenvolvimento mobile", "Banco de dados",
                            "Engenharia de software")),
            new Aluno("joana", "04", "Joana Siqueira", CIENCIAS_BIOLOGICAS, "4º semestre",
                    List.of("Educação ambiental", "Coleta e análise de água", "Ecologia de ecossistemas aquáticos",
                            "Microscopia", "Botânica", "Pesquisa de campo", "Oratória")),
            new Aluno("mateus", "05", "Mateus Pantoja", ENGENHARIA_SANITARIA, "6º semestre",
                    List.of("Eletrônica", "Sistemas embarcados", "Python", "Energias renováveis",
                            "Automação industrial")),
            new Aluno("davi", "06", "Davi Monteiro", CIENCIA_DA_COMPUTACAO, "2º semestre",
                    List.of("Java", "Banco de dados", "Desenvolvimento web", "Agroecologia", "Manejo de culturas",
                            "Extensão comunitária")));

    static final List<Projeto> PROJETOS = List.of(
            new Projeto("agua", "biologia", "Monitoramento da qualidade da água do lago da UHE de Tucuruí",
                    "Coleta mensal de amostras em pontos do reservatório, análise de parâmetros físico-químicos "
                            + "e publicação dos resultados para a comunidade.",
                    false, "Ciências biológicas", 3, 30, false,
                    List.of("Coleta e análise de água", "Química analítica", "Ecologia de ecossistemas aquáticos",
                            "Estatística", "Python")),
            new Projeto("fauna", "biologia", "Levantamento da fauna de peixes do reservatório de Tucuruí",
                    "Inventário das espécies de peixes capturadas pelos pescadores locais, com registro "
                            + "fotográfico e identificação em laboratório.",
                    false, "Ciências biológicas", 2, null, false,
                    List.of("Ecologia de ecossistemas aquáticos", "Pesquisa de campo", "Microscopia", "Estatística")),
            new Projeto("escolas", "biologia", "Educação ambiental nas escolas ribeirinhas",
                    "Oficinas sobre o uso consciente da água em escolas das comunidades ribeirinhas.",
                    true, "Ciências biológicas", 2, null, true,
                    List.of("Educação ambiental", "Extensão comunitária", "Oratória")),
            new Projeto("agricultura", "agrarias", "Sistema de apoio à agricultura familiar",
                    "Aplicação web para registrar o plantio e a colheita de pequenos produtores e planejar a "
                            + "venda na feira.",
                    true, "Ciências agrárias", 4, 30, false,
                    List.of("Manejo de culturas", "Agroecologia", "Desenvolvimento web", "Banco de dados",
                            "Extensão comunitária")),
            new Projeto("piscicultura", "agrarias", "Piscicultura em tanques-rede no lago de Tucuruí",
                    "Acompanhamento do crescimento de tambaquis em tanques-rede e da qualidade da água ao redor.",
                    false, "Ciências agrárias", 2, null, false,
                    List.of("Piscicultura", "Coleta e análise de água", "Estatística")),
            new Projeto("feira", "computacao", "Aplicativo para a feira municipal de Tucuruí",
                    "Aplicativo para os feirantes divulgarem produtos e preços do dia, com foco em uso simples "
                            + "no celular.",
                    true, "Computação", 3, 30, false,
                    List.of("Desenvolvimento mobile", "JavaScript", "Banco de dados", "Engenharia de software",
                            "Extensão comunitária")),
            new Projeto("cheias", "computacao", "Previsão do nível do rio Tocantins com aprendizado de máquina",
                    "Modelos de previsão do nível do rio a partir de séries históricas públicas, para apoiar "
                            + "a defesa civil.",
                    false, "Computação", 2, null, false,
                    List.of("Python", "Inteligência artificial", "Ciência de dados", "Estatística",
                            "Geoprocessamento")));

    static final List<Solicitacao> SOLICITACOES = List.of(
            new Solicitacao("ana", "cheias", "Trabalho com ciência de dados e gostaria de contribuir.",
                    Desfecho.ACEITA),
            new Solicitacao("mateus", "cheias", null, Desfecho.RECUSADA),
            new Solicitacao("caio", "feira", "Já fiz um aplicativo em React Native na disciplina.", Desfecho.PENDENTE),
            new Solicitacao("davi", "feira", "Tenho interesse em aprender desenvolvimento mobile.", Desfecho.PENDENTE),
            new Solicitacao("davi", "agricultura", "Minha família tem uma pequena roça e conheço a rotina.",
                    Desfecho.PENDENTE),
            new Solicitacao("joana", "agua", "Participei de coletas na disciplina de Ecologia.", Desfecho.PENDENTE),
            new Solicitacao("joana", "fauna", null, Desfecho.PENDENTE));
}
