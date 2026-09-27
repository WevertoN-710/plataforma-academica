package br.edu.ifpa.plataforma.identidade.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "identidade", name = "cadastro_pendente")
public class CadastroPendente {

    public static final Duration VALIDADE = Duration.ofMinutes(30);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String email;

    private String matricula;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected CadastroPendente() {
    }

    public static CadastroPendente deAluno(Matricula matricula, String tokenHash, Instant agora) {
        var cadastro = new CadastroPendente();
        cadastro.email = matricula.emailInstitucional();
        cadastro.matricula = matricula.valor();
        cadastro.tokenHash = tokenHash;
        cadastro.criadoEm = agora;
        cadastro.expiraEm = agora.plus(VALIDADE);
        return cadastro;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getMatricula() {
        return matricula;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }

    /** O link vale até o instante de expiração, exclusive. */
    public boolean expirado(Instant agora) {
        return !agora.isBefore(expiraEm);
    }
}
