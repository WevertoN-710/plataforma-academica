package br.edu.ifpa.plataforma.identidade.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Token de uso único emitido para uma conta que já existe, como o da recuperação de senha.
 * Só o hash é guardado; o valor vai apenas no e-mail.
 */
@Entity
@Table(schema = "identidade", name = "token_verificacao")
public class TokenDoUsuario {

    public static final Duration VALIDADE = Duration.ofMinutes(30);

    /** A V2 também aceita ALTERACAO_EMAIL, que entra quando a alteração de e-mail existir. */
    public enum Finalidade { RECUPERACAO }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Finalidade finalidade;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "usado_em")
    private Instant usadoEm;

    protected TokenDoUsuario() {
    }

    public static TokenDoUsuario deRecuperacao(UUID usuarioId, String tokenHash, Instant agora) {
        var token = new TokenDoUsuario();
        token.usuarioId = usuarioId;
        token.finalidade = Finalidade.RECUPERACAO;
        token.tokenHash = tokenHash;
        token.expiraEm = agora.plus(VALIDADE);
        return token;
    }

    /** Ainda não usado e dentro da validade, que vai até o instante de expiração, exclusive. */
    public boolean valido(Instant agora) {
        return usadoEm == null && agora.isBefore(expiraEm);
    }

    public void usar(Instant agora) {
        if (!valido(agora)) {
            throw new IllegalStateException("Token já usado ou expirado");
        }
        usadoEm = agora;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public Finalidade getFinalidade() {
        return finalidade;
    }
}
