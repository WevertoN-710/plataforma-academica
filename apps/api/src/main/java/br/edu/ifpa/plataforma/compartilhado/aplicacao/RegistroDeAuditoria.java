package br.edu.ifpa.plataforma.compartilhado.aplicacao;

import br.edu.ifpa.plataforma.compartilhado.Auditoria;
import br.edu.ifpa.plataforma.compartilhado.EventoAuditavel;
import br.edu.ifpa.plataforma.compartilhado.dominio.EventoAuditoria;
import br.edu.ifpa.plataforma.compartilhado.dominio.ResultadoAuditado;
import br.edu.ifpa.plataforma.compartilhado.infra.EventoAuditoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
class RegistroDeAuditoria implements Auditoria {

    private final EventoAuditoriaRepository eventos;
    private final Clock clock;

    RegistroDeAuditoria(EventoAuditoriaRepository eventos, Clock clock) {
        this.eventos = eventos;
        this.clock = clock;
    }

    // MANDATORY: esquecer a transação da ação vira erro, em vez de um registro que
    // sobreviveria à ação desfeita.
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarSucesso(EventoAuditavel evento) {
        gravar(evento, ResultadoAuditado.SUCESSO);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarFalha(EventoAuditavel evento) {
        gravar(evento, ResultadoAuditado.FALHA);
    }

    private void gravar(EventoAuditavel evento, ResultadoAuditado resultado) {
        eventos.save(EventoAuditoria.de(evento, resultado, clock.instant()));
    }
}
