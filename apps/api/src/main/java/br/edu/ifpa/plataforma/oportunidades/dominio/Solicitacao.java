package br.edu.ifpa.plataforma.oportunidades.dominio;

import br.edu.ifpa.plataforma.oportunidades.ConflitoNaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;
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

/** Pedido de um aluno para entrar numa oportunidade (RF-PES-04). */
@Entity
@Table(schema = "nucleo", name = "solicitacao")
public class Solicitacao {

    public static final int MENSAGEM_MAXIMA = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "oportunidade_id", nullable = false)
    private UUID oportunidadeId;

    @Column(name = "solicitante_id", nullable = false)
    private UUID solicitanteId;

    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusSolicitacao status;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "respondida_em")
    private Instant respondidaEm;

    @Version
    private long versao;

    protected Solicitacao() {
    }

    /** @throws OportunidadeInvalida mensagem fora das regras */
    public static Solicitacao nova(UUID oportunidadeId, UUID solicitanteId, String mensagem, Instant agora) {
        var solicitacao = new Solicitacao();
        solicitacao.oportunidadeId = oportunidadeId;
        solicitacao.solicitanteId = solicitanteId;
        solicitacao.mensagem = conferirMensagem(mensagem);
        solicitacao.status = StatusSolicitacao.PENDENTE;
        solicitacao.criadaEm = agora;
        return solicitacao;
    }

    public void aceitar(Instant agora) {
        responder(StatusSolicitacao.ACEITA, agora);
    }

    public void recusar(Instant agora) {
        responder(StatusSolicitacao.RECUSADA, agora);
    }

    public void cancelar(Instant agora) {
        responder(StatusSolicitacao.CANCELADA, agora);
    }

    public boolean pendente() {
        return status == StatusSolicitacao.PENDENTE;
    }

    // Só uma pendente muda de situação: aceitar, recusar ou cancelar duas vezes não vale.
    private void responder(StatusSolicitacao novo, Instant agora) {
        if (!pendente()) {
            throw new ConflitoNaOportunidade("Esta solicitação já foi respondida ou cancelada.");
        }
        this.status = novo;
        this.respondidaEm = agora;
    }

    private static String conferirMensagem(String informada) {
        String mensagem = Textos.aparar(informada);
        if (mensagem != null && Textos.tamanho(mensagem) > MENSAGEM_MAXIMA) {
            throw new OportunidadeInvalida(
                    "A mensagem deve ter no máximo %d caracteres.".formatted(MENSAGEM_MAXIMA));
        }
        return Textos.variasLinhas(mensagem, "A mensagem");
    }

    public UUID getId() {
        return id;
    }

    public UUID getOportunidadeId() {
        return oportunidadeId;
    }

    public UUID getSolicitanteId() {
        return solicitanteId;
    }

    public String getMensagem() {
        return mensagem;
    }

    public StatusSolicitacao getStatus() {
        return status;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public Instant getRespondidaEm() {
        return respondidaEm;
    }
}
