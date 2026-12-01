package br.edu.ifpa.plataforma.perfil.dominio;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Perfil de uma conta (RF-NUC-08), com as competências escolhidas da taxonomia (RF-NUC-09). */
@Entity
@Table(schema = "nucleo", name = "perfil")
public class Perfil {

    /** No máximo 15 competências por perfil (RNF-SEG-24). */
    public static final int MAXIMO_DE_COMPETENCIAS = 15;

    // O mesmo id da conta em identidade, sem chave estrangeira entre os schemas.
    @Id
    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(name = "nome_exibicao", nullable = false)
    private String nomeExibicao;

    @Column(name = "curso_id")
    private UUID cursoId;

    private String periodo;

    private String apresentacao;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    // Nulo enquanto o perfil não foi gravado: é assim que o Spring Data sabe que é novo.
    @Version
    private Long versao;

    @ElementCollection
    @CollectionTable(schema = "nucleo", name = "perfil_competencia", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "competencia_id", nullable = false)
    private Set<UUID> competencias = new HashSet<>();

    protected Perfil() {
    }

    public static Perfil novo(UUID usuarioId, DadosDoPerfil dados, Instant agora) {
        var perfil = new Perfil();
        perfil.usuarioId = usuarioId;
        perfil.atualizar(dados, agora);
        return perfil;
    }

    public void atualizar(DadosDoPerfil dados, Instant agora) {
        this.nomeExibicao = dados.nomeExibicao();
        this.cursoId = dados.cursoId();
        this.periodo = dados.periodo();
        this.apresentacao = dados.apresentacao();
        this.atualizadoEm = agora;
    }

    /**
     * Substitui todas as competências. A existência dos ids na taxonomia é conferida antes,
     * na aplicação.
     *
     * @throws PerfilInvalido acima do limite, com id repetido ou nulo
     */
    public void substituirCompetencias(Collection<UUID> escolhidas, Instant agora) {
        Set<UUID> conferidas = conferirEscolha(escolhidas);
        this.competencias.clear();
        this.competencias.addAll(conferidas);
        this.atualizadoEm = agora;
    }

    /** As regras da lista de competências que não dependem da taxonomia. */
    public static Set<UUID> conferirEscolha(Collection<UUID> escolhidas) {
        if (escolhidas == null) {
            throw new PerfilInvalido("Informe a lista de competências.");
        }
        if (escolhidas.size() > MAXIMO_DE_COMPETENCIAS) {
            throw new PerfilInvalido("Escolha no máximo %d competências.".formatted(MAXIMO_DE_COMPETENCIAS));
        }
        if (escolhidas.stream().anyMatch(Objects::isNull)) {
            throw new PerfilInvalido("A lista de competências contém um item inválido.");
        }
        var unicas = new HashSet<>(escolhidas);
        if (unicas.size() != escolhidas.size()) {
            throw new PerfilInvalido("A lista de competências contém itens repetidos.");
        }
        return unicas;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public String getNomeExibicao() {
        return nomeExibicao;
    }

    public UUID getCursoId() {
        return cursoId;
    }

    public String getPeriodo() {
        return periodo;
    }

    public String getApresentacao() {
        return apresentacao;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Set<UUID> getCompetencias() {
        return Set.copyOf(competencias);
    }
}
