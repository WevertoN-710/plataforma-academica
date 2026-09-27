package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// Os valores chegam já em minúsculas (ADR 0023). As consultas valem para qualquer conta,
// em qualquer status.
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    // Só para aluno: com matrícula nula, o Spring Data geraria "matricula is null" e
    // encontraria qualquer servidor.
    boolean existsByMatriculaOrEmail(String matricula, String email);

    boolean existsByEmail(String email);
}
