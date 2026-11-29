package br.edu.ifpa.plataforma.identidade.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/**
 * Conta da plataforma. Só passa a existir quando o cadastro é concluído, na ativação
 * pelo link enviado ao e-mail institucional.
 */
@Entity
@Table(schema = "identidade", name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_conta", nullable = false)
    private TipoConta tipoConta;

    private String matricula;

    @Column(nullable = false)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusConta status;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "ultimo_acesso_em")
    private Instant ultimoAcessoEm;

    @Version
    private long versao;

    protected Usuario() {
    }

    /** Aluno que concluiu a ativação: a conta já nasce ativa, com o e-mail institucional. */
    public static Usuario alunoAtivo(Matricula matricula, String senhaHash, Instant agora) {
        var usuario = new Usuario();
        usuario.tipoConta = TipoConta.ALUNO;
        usuario.matricula = matricula.valor();
        usuario.email = matricula.emailInstitucional();
        usuario.senhaHash = senhaHash;
        usuario.status = StatusConta.ATIVA;
        usuario.criadoEm = agora;
        return usuario;
    }

    /**
     * Servidor que concluiu a ativação. Nasce ativo e sem matrícula; o papel básico
     * {@link Papel#SERVIDOR} é gravado à parte ({@link PapelUsuario#servidorNaAtivacao}).
     */
    public static Usuario servidorAtivo(EmailDeServidor email, String senhaHash, Instant agora) {
        var usuario = new Usuario();
        usuario.tipoConta = TipoConta.SERVIDOR;
        usuario.email = email.valor();
        usuario.senhaHash = senhaHash;
        usuario.status = StatusConta.ATIVA;
        usuario.criadoEm = agora;
        return usuario;
    }

    /** Recebe o hash já calculado; a política de senha é conferida antes, na aplicação. */
    public void trocarSenha(String novoHash) {
        this.senhaHash = novoHash;
    }

    public UUID getId() {
        return id;
    }

    public TipoConta getTipoConta() {
        return tipoConta;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public StatusConta getStatus() {
        return status;
    }
}
