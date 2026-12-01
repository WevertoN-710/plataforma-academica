package br.edu.ifpa.plataforma.oportunidades.dominio;

import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import br.edu.ifpa.plataforma.oportunidades.StatusOportunidade;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Oportunidade genérica de cooperação: hoje, projeto de pesquisa ou extensão. */
@Entity
@Table(schema = "nucleo", name = "oportunidade")
public class Oportunidade {

    public static final int TITULO_MINIMO = 5;
    public static final int TITULO_MAXIMO = 120;
    public static final int DESCRICAO_MAXIMA = 2000;
    public static final int VAGAS_MINIMAS = 1;
    public static final int VAGAS_MAXIMAS = 20;
    /** No máximo 10 competências exigidas (RNF-SEG-24). */
    public static final int MAXIMO_DE_COMPETENCIAS = 10;
    /** O prazo de inscrição é um dia do calendário do campus. */
    public static final ZoneId FUSO_DO_CAMPUS = ZoneId.of("America/Belem");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoOportunidade tipo;

    @Column(name = "autor_id", nullable = false)
    private UUID autorId;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusOportunidade status;

    @Column(nullable = false)
    private int vagas;

    @Column(name = "inscricoes_ate")
    private LocalDate inscricoesAte;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Version
    private long versao;

    // Coluna gerada pelo banco: título e descrição em minúsculas e sem acentos.
    @Column(name = "texto_busca", insertable = false, updatable = false)
    private String textoBusca;

    @ElementCollection
    @CollectionTable(schema = "nucleo", name = "oportunidade_competencia",
            joinColumns = @JoinColumn(name = "oportunidade_id"))
    @Column(name = "competencia_id", nullable = false)
    private Set<UUID> competencias = new HashSet<>();

    protected Oportunidade() {
    }

    /**
     * Confere e cria. A existência das competências na taxonomia é conferida antes, na aplicação.
     *
     * @throws OportunidadeInvalida campos fora das regras
     */
    public static Oportunidade publicar(TipoOportunidade tipo, UUID autorId, String titulo, String descricao,
                                        Integer vagas, LocalDate inscricoesAte, Collection<UUID> competencias,
                                        Instant agora) {
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(autorId, "autorId");
        var oportunidade = new Oportunidade();
        oportunidade.tipo = tipo;
        oportunidade.autorId = autorId;
        oportunidade.titulo = conferirTitulo(titulo);
        oportunidade.descricao = conferirDescricao(descricao);
        oportunidade.vagas = conferirVagas(vagas);
        oportunidade.inscricoesAte = conferirPrazo(inscricoesAte, agora);
        oportunidade.competencias.addAll(conferirCompetencias(competencias));
        oportunidade.status = StatusOportunidade.ABERTA;
        oportunidade.criadoEm = agora;
        return oportunidade;
    }

    /** Encerra as inscrições. As solicitações já pendentes ainda podem ser respondidas. */
    public void encerrar() {
        this.status = StatusOportunidade.ENCERRADA;
    }

    /** Aberta e, se houver prazo, ainda no último dia dele ou antes (RN-10). */
    public boolean aceitaSolicitacoes(Instant agora) {
        return status == StatusOportunidade.ABERTA
                && (inscricoesAte == null || !LocalDate.ofInstant(agora, FUSO_DO_CAMPUS).isAfter(inscricoesAte));
    }

    public boolean ehAutor(UUID usuarioId) {
        return autorId.equals(usuarioId);
    }

    private static String conferirTitulo(String informado) {
        String titulo = Textos.aparar(informado);
        if (titulo == null || Textos.tamanho(titulo) < TITULO_MINIMO || Textos.tamanho(titulo) > TITULO_MAXIMO) {
            throw new OportunidadeInvalida(
                    "O título deve ter de %d a %d caracteres.".formatted(TITULO_MINIMO, TITULO_MAXIMO));
        }
        return Textos.linhaUnica(titulo, "O título");
    }

    private static String conferirDescricao(String informada) {
        String descricao = Textos.aparar(informada);
        if (descricao == null) {
            throw new OportunidadeInvalida("Informe a descrição.");
        }
        if (Textos.tamanho(descricao) > DESCRICAO_MAXIMA) {
            throw new OportunidadeInvalida(
                    "A descrição deve ter no máximo %d caracteres.".formatted(DESCRICAO_MAXIMA));
        }
        return Textos.variasLinhas(descricao, "A descrição");
    }

    private static int conferirVagas(Integer vagas) {
        if (vagas == null || vagas < VAGAS_MINIMAS || vagas > VAGAS_MAXIMAS) {
            throw new OportunidadeInvalida(
                    "O número de vagas deve ser de %d a %d.".formatted(VAGAS_MINIMAS, VAGAS_MAXIMAS));
        }
        return vagas;
    }

    // Um prazo já vencido publicaria algo que nasce fechado.
    private static LocalDate conferirPrazo(LocalDate prazo, Instant agora) {
        if (prazo != null && prazo.isBefore(LocalDate.ofInstant(agora, FUSO_DO_CAMPUS))) {
            throw new OportunidadeInvalida("O prazo de inscrição não pode estar no passado.");
        }
        return prazo;
    }

    /** As regras da lista de competências que não dependem da taxonomia. */
    public static Set<UUID> conferirCompetencias(Collection<UUID> escolhidas) {
        if (escolhidas == null || escolhidas.isEmpty()) {
            throw new OportunidadeInvalida("Escolha ao menos uma competência.");
        }
        if (escolhidas.size() > MAXIMO_DE_COMPETENCIAS) {
            throw new OportunidadeInvalida(
                    "Escolha no máximo %d competências.".formatted(MAXIMO_DE_COMPETENCIAS));
        }
        if (escolhidas.stream().anyMatch(Objects::isNull)) {
            throw new OportunidadeInvalida("A lista de competências contém um item inválido.");
        }
        var unicas = new HashSet<>(escolhidas);
        if (unicas.size() != escolhidas.size()) {
            throw new OportunidadeInvalida("A lista de competências contém itens repetidos.");
        }
        return unicas;
    }

    public UUID getId() {
        return id;
    }

    public TipoOportunidade getTipo() {
        return tipo;
    }

    public UUID getAutorId() {
        return autorId;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public StatusOportunidade getStatus() {
        return status;
    }

    public int getVagas() {
        return vagas;
    }

    public LocalDate getInscricoesAte() {
        return inscricoesAte;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Set<UUID> getCompetencias() {
        return Set.copyOf(competencias);
    }
}
