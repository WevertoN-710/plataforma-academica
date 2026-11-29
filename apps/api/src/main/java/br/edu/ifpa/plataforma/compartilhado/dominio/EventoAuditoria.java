package br.edu.ifpa.plataforma.compartilhado.dominio;

import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Registro da trilha de auditoria. Nunca muda depois de gravado: o banco também recusa. */
@Entity
@Immutable
@Table(schema = "auditoria", name = "evento_auditoria")
public class EventoAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ocorrido_em", nullable = false)
    private Instant ocorridoEm;

    @Column(name = "ator_id")
    private UUID atorId;

    @Column(nullable = false)
    private String acao;

    @Column(name = "alvo_tipo")
    private String alvoTipo;

    @Column(name = "alvo_id")
    private UUID alvoId;

    @Column(name = "origem_ip")
    private String origemIp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResultadoAuditado resultado;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> detalhes;

    protected EventoAuditoria() {
    }

    public static EventoAuditoria de(EventoAuditavel dados, ResultadoAuditado resultado, Instant agora) {
        var evento = new EventoAuditoria();
        evento.ocorridoEm = agora;
        evento.atorId = dados.atorId();
        evento.acao = dados.acao().name();
        evento.alvoTipo = dados.alvoTipo() == null ? null : dados.alvoTipo().name();
        evento.alvoId = dados.alvoId();
        evento.origemIp = dados.origemIp();
        evento.resultado = resultado;
        evento.detalhes = emTexto(dados.detalhes());
        return evento;
    }

    private static Map<String, String> emTexto(Map<String, Enum<?>> detalhes) {
        if (detalhes.isEmpty()) {
            return null;
        }
        var texto = new TreeMap<String, String>();
        detalhes.forEach((nome, valor) -> texto.put(nome, valor.name()));
        return texto;
    }

    public UUID getId() {
        return id;
    }
}
