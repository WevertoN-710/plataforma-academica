package br.edu.ifpa.plataforma.pesquisa.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.OportunidadeDoAutor;
import br.edu.ifpa.plataforma.oportunidades.ResumoDaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.SituacaoNaOportunidade;
import br.edu.ifpa.plataforma.perfil.CompetenciaDaTaxonomia;
import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;
import br.edu.ifpa.plataforma.pesquisa.dominio.Projeto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Tipos de entrada e saída dos casos de uso do módulo. */
public final class Projetos {

    private Projetos() {
    }

    public record Novo(String titulo, String descricao, Modalidade modalidade, String area, String orientadorNome,
                       Integer vagas, LocalDate inscricoesAte, List<UUID> competencias) {
    }

    /** Uma oportunidade e o projeto de mesmo id. */
    public record Resumido(ResumoDaOportunidade oportunidade, Projeto projeto) {
    }

    /**
     * Detalhe visto por uma pessoa: inclui as competências exigidas que ela também tem e a
     * relação dela com o projeto.
     *
     * @param nomeDoAutor nulo se o autor ainda não criou o perfil
     */
    public record Detalhado(ResumoDaOportunidade oportunidade, Projeto projeto, String nomeDoAutor,
                            List<CompetenciaDaTaxonomia> competenciasEmComum, SituacaoNaOportunidade situacao) {
    }

    public record DoAutor(OportunidadeDoAutor publicado, Projeto projeto) {
    }
}
