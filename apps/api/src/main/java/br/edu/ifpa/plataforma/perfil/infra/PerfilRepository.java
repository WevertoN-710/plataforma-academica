package br.edu.ifpa.plataforma.perfil.infra;

import br.edu.ifpa.plataforma.perfil.dominio.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PerfilRepository extends JpaRepository<Perfil, UUID> {
}
