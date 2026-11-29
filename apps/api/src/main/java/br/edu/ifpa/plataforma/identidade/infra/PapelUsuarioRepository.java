package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.PapelUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PapelUsuarioRepository extends JpaRepository<PapelUsuario, UUID> {

    List<PapelUsuario> findByUsuarioIdAndRevogadoEmIsNull(UUID usuarioId);
}
