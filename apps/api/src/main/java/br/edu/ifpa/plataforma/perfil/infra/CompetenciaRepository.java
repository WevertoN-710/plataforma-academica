package br.edu.ifpa.plataforma.perfil.infra;

import br.edu.ifpa.plataforma.perfil.dominio.Competencia;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CompetenciaRepository extends JpaRepository<Competencia, UUID> {

    /**
     * Busca pela coluna já normalizada; o termo chega normalizado do mesmo jeito
     * ({@link Competencia#normalizarParaBusca}). O Spring Data escapa {@code %} e {@code _}.
     */
    List<Competencia> findByNomeBuscaContainingOrderByAreaAscNomeAsc(String termo, Limit limite);

    List<Competencia> findAllByOrderByAreaAscNomeAsc(Limit limite);

    List<Competencia> findByIdInOrderByAreaAscNomeAsc(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);

    @Query("select distinct c.area from Competencia c order by c.area")
    List<String> areas();
}
