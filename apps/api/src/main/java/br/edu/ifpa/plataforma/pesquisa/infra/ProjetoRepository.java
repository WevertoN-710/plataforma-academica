package br.edu.ifpa.plataforma.pesquisa.infra;

import br.edu.ifpa.plataforma.pesquisa.dominio.Projeto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ProjetoRepository extends JpaRepository<Projeto, UUID> {

    @Query("select p.oportunidadeId from Projeto p where p.area = :area")
    List<UUID> idsDaArea(String area);
}
