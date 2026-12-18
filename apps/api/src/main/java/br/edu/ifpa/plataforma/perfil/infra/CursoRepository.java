package br.edu.ifpa.plataforma.perfil.infra;

import br.edu.ifpa.plataforma.perfil.dominio.Curso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CursoRepository extends JpaRepository<Curso, UUID> {

    // SUPERIOR, TECNICO_INTEGRADO e TECNICO_SUBSEQUENTE (ordem alfabética do nível), e por
    // nome dentro de cada um.
    List<Curso> findAllByOrderByNivelAscNomeAsc();

    Optional<Curso> findByCodigo(String codigo);
}
