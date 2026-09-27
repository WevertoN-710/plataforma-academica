package br.edu.ifpa.plataforma.identidade.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Papel concedido a uma conta. Revogar preenche {@code revogadoEm}; o registro fica. */
@Entity
@Table(schema = "identidade", name = "papel_usuario")
public class PapelUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Papel papel;

    @Column(name = "curso_id")
    private UUID cursoId;

    @Column(name = "concedido_por")
    private UUID concedidoPor;

    @Column(name = "concedido_em", nullable = false)
    private Instant concedidoEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;

    protected PapelUsuario() {
    }

    /**
     * Papel básico que todo servidor recebe ao ativar a conta. Automático, por isso sem
     * {@code concedidoPor}. O e-mail institucional prova o vínculo, não o cargo.
     */
    public static PapelUsuario servidorNaAtivacao(UUID usuarioId, Instant agora) {
        var papel = new PapelUsuario();
        papel.usuarioId = usuarioId;
        papel.papel = Papel.SERVIDOR;
        papel.concedidoEm = agora;
        return papel;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public Papel getPapel() {
        return papel;
    }
}
