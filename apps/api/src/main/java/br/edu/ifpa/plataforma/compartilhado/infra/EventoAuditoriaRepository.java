package br.edu.ifpa.plataforma.compartilhado.infra;

import br.edu.ifpa.plataforma.compartilhado.dominio.EventoAuditoria;
import org.springframework.data.repository.Repository;

import java.util.UUID;

// Só inclusão: Repository, e não JpaRepository, para não herdar os métodos de exclusão.
public interface EventoAuditoriaRepository extends Repository<EventoAuditoria, UUID> {

    EventoAuditoria save(EventoAuditoria evento);
}
