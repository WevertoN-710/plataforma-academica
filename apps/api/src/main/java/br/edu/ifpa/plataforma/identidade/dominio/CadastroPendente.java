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

@Entity
@Table(schema = "identidade", name = "cadastro_pendente")
public class CadastroPendente {

    public static final Duration VALIDADE = Duration.ofMinutes(30);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_conta", nullable = false)
    private TipoConta tipoConta;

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
        var cadastro = novo(TipoConta.ALUNO, matricula.emailInstitucional(), tokenHash, agora);
        cadastro.matricula = matricula.valor();
        return cadastro;
    }

    public static CadastroPendente deServidor(EmailDeServidor email, String tokenHash, Instant agora) {
        return novo(TipoConta.SERVIDOR, email.valor(), tokenHash, agora);
    }

    private static CadastroPendente novo(TipoConta tipo, String email, String tokenHash, Instant agora) {
        var cadastro = new CadastroPendente();
        cadastro.tipoConta = tipo;
        cadastro.email = email;
        cadastro.tokenHash = tokenHash;
        cadastro.criadoEm = agora;
        cadastro.expiraEm = agora.plus(VALIDADE);
        return cadastro;
    }

    public UUID getId() {
        return id;
    }

    public TipoConta getTipoConta() {
        return tipoConta;
    }

    public String getEmail() {
        return email;
    }

    /** Nula para servidor. */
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
