package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    /** Qualquer conta, em qualquer status. Os dois valores chegam já em minúsculas (ADR 0023). */
    boolean existsByMatriculaOrEmail(String matricula, String email);
}
