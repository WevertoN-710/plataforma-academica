package br.edu.ifpa.plataforma.compartilhado;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

/**
 * O que um módulo informa à {@link Auditoria}. Ação, tipo do alvo e valores dos detalhes
 * só aceitam constantes de enum: senha, token, hash, matrícula ou corpo da requisição não
 * têm por onde entrar.
 *
 * @param atorId   quem agiu; nulo em ações anônimas ou do sistema
 * @param alvoTipo tipo do recurso afetado; nulo se não houver
 * @param origemIp endereço de quem fez o pedido; nulo se não houver
 */
public record EventoAuditavel(
        Enum<?> acao,
        UUID atorId,
        Enum<?> alvoTipo,
        UUID alvoId,
        String origemIp,
        Map<String, Enum<?>> detalhes) {

    public EventoAuditavel {
        Objects.requireNonNull(acao, "acao");
        origemIp = semZona(origemIp);
        detalhes = Map.copyOf(detalhes);
    }

    public static EventoAuditavel daAcao(Enum<?> acao) {
        return new EventoAuditavel(acao, null, null, null, null, Map.of());
    }

    public EventoAuditavel comAtor(UUID id) {
        return new EventoAuditavel(acao, id, alvoTipo, alvoId, origemIp, detalhes);
    }

    public EventoAuditavel comAlvo(Enum<?> tipo, UUID id) {
        return new EventoAuditavel(acao, atorId, tipo, id, origemIp, detalhes);
    }

    public EventoAuditavel comOrigemIp(String ip) {
        return new EventoAuditavel(acao, atorId, alvoTipo, alvoId, ip, detalhes);
    }

    public EventoAuditavel comDetalhe(String nome, Enum<?> valor) {
        var novos = new TreeMap<String, Enum<?>>(detalhes);
        novos.put(nome, valor);
        return new EventoAuditavel(acao, atorId, alvoTipo, alvoId, origemIp, novos);
    }

    // IPv6 de enlace local chega com a zona ("fe80::1%eth0"): ela só tem sentido no próprio
    // servidor e pode passar do tamanho da coluna.
    private static String semZona(String ip) {
        return ip == null ? null : ip.split("%", 2)[0];
    }
}
