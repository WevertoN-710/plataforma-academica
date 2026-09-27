package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface CadastroPendenteRepository extends JpaRepository<CadastroPendente, UUID> {

    @Modifying
    @Query("delete from CadastroPendente c where c.matricula = :matricula")
    void removerPorMatricula(String matricula);
}
