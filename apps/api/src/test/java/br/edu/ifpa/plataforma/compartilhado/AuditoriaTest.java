package br.edu.ifpa.plataforma.compartilhado;

import br.edu.ifpa.plataforma.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AuditoriaTest {

    private enum Acao { ACAO_DE_TESTE }

    private enum Alvo { RECURSO_DE_TESTE }

    private enum Motivo { BLOQUEIO, CREDENCIAL }

    @Autowired
    Auditoria auditoria;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transacao;

    // Identifica o evento de cada teste: a trilha não pode ser limpa entre eles.
    private final UUID ator = UUID.randomUUID();

    @Test
    void gravaTodosOsCampos() {
        UUID alvo = UUID.randomUUID();

        registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE)
                .comAtor(ator)
                .comAlvo(Alvo.RECURSO_DE_TESTE, alvo)
                .comOrigemIp("203.0.113.7")
                .comDetalhe("motivo", Motivo.BLOQUEIO)
                .comDetalhe("anterior", Motivo.CREDENCIAL));

        Map<String, Object> evento = jdbc.sql("""
                        select id, ocorrido_em, acao, alvo_tipo, alvo_id, origem_ip, resultado,
                               detalhes ->> 'motivo' as motivo, detalhes ->> 'anterior' as anterior
                          from auditoria.evento_auditoria where ator_id = ?
                        """)
                .param(ator)
                .query().singleRow();
        assertThat(evento.get("id")).isNotNull();
        assertThat(((java.sql.Timestamp) evento.get("ocorrido_em")).toInstant())
                .isCloseTo(Instant.now(), within(Duration.ofMinutes(1)));
        assertThat(evento)
                .containsEntry("acao", "ACAO_DE_TESTE")
                .containsEntry("alvo_tipo", "RECURSO_DE_TESTE")
                .containsEntry("alvo_id", alvo)
                .containsEntry("origem_ip", "203.0.113.7")
                .containsEntry("resultado", "SUCESSO")
                .containsEntry("motivo", "BLOQUEIO")
                .containsEntry("anterior", "CREDENCIAL");
    }

    @Test
    void camposOpcionaisFicamNulos() {
        registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator));

        Map<String, Object> evento = jdbc.sql("""
                        select alvo_tipo, alvo_id, origem_ip, detalhes
                          from auditoria.evento_auditoria where ator_id = ?
                        """)
                .param(ator)
                .query().singleRow();
        assertThat(evento.values()).containsOnlyNulls();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2001:0db8:0000:0000:0000:ff00:0042:8329",
            "0000:0000:0000:0000:0000:ffff:255.255.255.255"})
    void comportaIpv6(String ip) {
        registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator).comOrigemIp(ip));

        assertThat(origemIp()).isEqualTo(ip);
    }

    @Test
    void zonaDoIpv6EhDescartada() {
        registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator)
                .comOrigemIp("fe80:0:0:0:a00:27ff:fe4e:66a1%interface-de-nome-longo"));

        assertThat(origemIp()).isEqualTo("fe80:0:0:0:a00:27ff:fe4e:66a1");
    }

    @Test
    void sucessoEhDesfeitoComATransacaoDaAcao() {
        transacao.executeWithoutResult(status -> {
            auditoria.registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator));
            status.setRollbackOnly();
        });

        assertThat(eventos()).isZero();
    }

    @Test
    void sucessoForaDeTransacaoEhRecusado() {
        var evento = EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator);

        assertThatThrownBy(() -> auditoria.registrarSucesso(evento))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(eventos()).isZero();
    }

    @Test
    void falhaEhGravadaMesmoSemTransacao() {
        auditoria.registrarFalha(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator)
                .comDetalhe("motivo", Motivo.CREDENCIAL));

        assertThat(resultado()).isEqualTo("FALHA");
    }

    @Test
    void falhaSobreviveATransacaoDesfeita() {
        transacao.executeWithoutResult(status -> {
            auditoria.registrarFalha(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator));
            status.setRollbackOnly();
        });

        assertThat(resultado()).isEqualTo("FALHA");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "update auditoria.evento_auditoria set acao = 'ADULTERADA'",
            "update auditoria.evento_auditoria set acao = 'ADULTERADA' where false",
            "delete from auditoria.evento_auditoria",
            "truncate auditoria.evento_auditoria"})
    void bancoRecusaAlterarOuApagar(String comando) {
        registrarSucesso(EventoAuditavel.daAcao(Acao.ACAO_DE_TESTE).comAtor(ator));

        assertThatThrownBy(() -> jdbc.sql(comando).update())
                .isInstanceOf(DataAccessException.class)
                .rootCause().hasMessageContaining("somente de inclusão");

        assertThat(eventos()).isEqualTo(1);
        Integer adulterados = jdbc.sql("select count(*) from auditoria.evento_auditoria where acao = 'ADULTERADA'")
                .query(Integer.class).single();
        assertThat(adulterados).isZero();
    }

    @Test
    void bancoRecusaResultadoDesconhecido() {
        assertThatThrownBy(() -> jdbc.sql("""
                        insert into auditoria.evento_auditoria (acao, resultado) values ('ACAO_DE_TESTE', 'TALVEZ')
                        """).update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void registrarSucesso(EventoAuditavel evento) {
        transacao.executeWithoutResult(status -> auditoria.registrarSucesso(evento));
    }

    private int eventos() {
        return jdbc.sql("select count(*) from auditoria.evento_auditoria where ator_id = ?")
                .param(ator)
                .query(Integer.class).single();
    }

    private String resultado() {
        return jdbc.sql("select resultado from auditoria.evento_auditoria where ator_id = ?")
                .param(ator)
                .query(String.class).single();
    }

    private String origemIp() {
        return jdbc.sql("select origem_ip from auditoria.evento_auditoria where ator_id = ?")
                .param(ator)
                .query(String.class).single();
    }
}
