package br.edu.ifpa.plataforma.oportunidades.dominio;

import br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

/** Quem faz parte da equipe de uma oportunidade: o autor e os membros aceitos. */
@Entity
@Table(schema = "nucleo", name = "participante")
public class Participante implements Persistable<Participante.Chave> {

    @Embeddable
    public record Chave(@Column(name = "oportunidade_id") UUID oportunidadeId,
                        @Column(name = "usuario_id") UUID usuarioId) {
    }

    @EmbeddedId
    private Chave chave;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelNaEquipe papel;

    @Column(name = "entrou_em", nullable = false)
    private Instant entrouEm;

    // A chave é atribuída, não gerada: sem isto o save() faria um SELECT antes do INSERT
    // e, numa corrida, um merge em vez de esbarrar na chave primária.
    @Transient
    private boolean novo;

    protected Participante() {
    }

    public static Participante autor(UUID oportunidadeId, UUID usuarioId, Instant agora) {
        return novo(oportunidadeId, usuarioId, PapelNaEquipe.AUTOR, agora);
    }

    public static Participante membro(UUID oportunidadeId, UUID usuarioId, Instant agora) {
        return novo(oportunidadeId, usuarioId, PapelNaEquipe.MEMBRO, agora);
    }

    private static Participante novo(UUID oportunidadeId, UUID usuarioId, PapelNaEquipe papel, Instant agora) {
        var participante = new Participante();
        participante.chave = new Chave(oportunidadeId, usuarioId);
        participante.papel = papel;
        participante.entrouEm = agora;
        participante.novo = true;
        return participante;
    }

    @Override
    public Chave getId() {
        return chave;
    }

    @Override
    public boolean isNew() {
        return novo;
    }

    public UUID getOportunidadeId() {
        return chave.oportunidadeId();
    }

    public UUID getUsuarioId() {
        return chave.usuarioId();
    }

    public PapelNaEquipe getPapel() {
        return papel;
    }

    public Instant getEntrouEm() {
        return entrouEm;
    }
}
