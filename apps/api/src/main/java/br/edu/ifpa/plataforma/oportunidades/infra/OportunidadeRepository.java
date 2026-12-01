package br.edu.ifpa.plataforma.oportunidades.infra;

import br.edu.ifpa.plataforma.oportunidades.StatusOportunidade;
import br.edu.ifpa.plataforma.oportunidades.TipoOportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OportunidadeRepository extends JpaRepository<Oportunidade, UUID> {

    /**
     * Lê a oportunidade bloqueando a linha até o fim da transação ({@code SELECT ... FOR
     * UPDATE}): dois aceites ao mesmo tempo conferem as vagas um depois do outro
     * (RN-08, RNF-SEG-30).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Oportunidade o where o.id = :id")
    Optional<Oportunidade> findByIdParaAtualizar(UUID id);

    // Busca pela coluna já normalizada (texto_busca); o Spring Data escapa % e _ do termo.
    Page<Oportunidade> findByTipoAndStatus(TipoOportunidade tipo, StatusOportunidade status, Pageable pagina);

    Page<Oportunidade> findByTipoAndStatusAndTextoBuscaContaining(TipoOportunidade tipo, StatusOportunidade status,
                                                                  String termo, Pageable pagina);

    Page<Oportunidade> findByTipoAndStatusAndIdIn(TipoOportunidade tipo, StatusOportunidade status,
                                                  Collection<UUID> ids, Pageable pagina);

    Page<Oportunidade> findByTipoAndStatusAndTextoBuscaContainingAndIdIn(
            TipoOportunidade tipo, StatusOportunidade status, String termo, Collection<UUID> ids, Pageable pagina);

    List<Oportunidade> findByTipoAndAutorIdOrderByCriadoEmDesc(TipoOportunidade tipo, UUID autorId);
}
