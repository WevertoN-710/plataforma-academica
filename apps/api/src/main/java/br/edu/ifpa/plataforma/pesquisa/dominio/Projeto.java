package br.edu.ifpa.plataforma.pesquisa.dominio;

import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.util.Collection;
import java.util.UUID;

/**
 * O que é próprio de um projeto de pesquisa ou extensão. Título, descrição, vagas,
 * competências e equipe ficam na oportunidade de mesmo id (módulo oportunidades).
 */
@Entity
@Table(schema = "pesquisa", name = "projeto")
public class Projeto implements Persistable<UUID> {

    public static final int ORIENTADOR_MINIMO = 2;
    public static final int ORIENTADOR_MAXIMO = 80;

    @Id
    @Column(name = "oportunidade_id")
    private UUID oportunidadeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Modalidade modalidade;

    @Column(nullable = false)
    private String area;

    @Column(name = "orientador_nome")
    private String orientadorNome;

    // O id vem da oportunidade: sem isto o save() faria um SELECT antes do INSERT.
    @Transient
    private boolean novo;

    protected Projeto() {
    }

    /** Os campos já passaram por {@link #conferirOrientador} e pela conferência da área. */
    public static Projeto novo(UUID oportunidadeId, Modalidade modalidade, String area, String orientadorNome) {
        var projeto = new Projeto();
        projeto.oportunidadeId = oportunidadeId;
        projeto.modalidade = modalidade;
        projeto.area = area;
        projeto.orientadorNome = orientadorNome;
        projeto.novo = true;
        return projeto;
    }

    /**
     * @param areas as áreas da taxonomia de competências
     * @throws OportunidadeInvalida modalidade ausente ou área fora da taxonomia
     */
    public static void conferirClassificacao(Modalidade modalidade, String area, Collection<String> areas) {
        if (modalidade == null) {
            throw new OportunidadeInvalida("Informe a modalidade: pesquisa ou extensão.");
        }
        if (area == null || !areas.contains(area)) {
            throw new OportunidadeInvalida("Escolha uma das áreas da lista.");
        }
    }

    /**
     * @return o nome aparado, ou nulo se em branco
     * @throws OportunidadeInvalida fora do tamanho ou com caracteres de controle
     */
    public static String conferirOrientador(String orientadorNome) {
        String orientador = orientadorNome == null || orientadorNome.isBlank() ? null : orientadorNome.strip();
        if (orientador == null) {
            return null;
        }
        int tamanho = orientador.codePointCount(0, orientador.length());
        if (tamanho < ORIENTADOR_MINIMO || tamanho > ORIENTADOR_MAXIMO) {
            throw new OportunidadeInvalida("O nome do orientador deve ter de %d a %d caracteres."
                    .formatted(ORIENTADOR_MINIMO, ORIENTADOR_MAXIMO));
        }
        if (orientador.codePoints().anyMatch(Character::isISOControl)) {
            throw new OportunidadeInvalida("O nome do orientador contém caracteres não permitidos.");
        }
        return orientador;
    }

    @Override
    public UUID getId() {
        return oportunidadeId;
    }

    @Override
    public boolean isNew() {
        return novo;
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public String getArea() {
        return area;
    }

    public String getOrientadorNome() {
        return orientadorNome;
    }
}
