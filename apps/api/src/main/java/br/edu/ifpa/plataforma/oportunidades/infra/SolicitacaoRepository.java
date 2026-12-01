package br.edu.ifpa.plataforma.oportunidades.infra;

import br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao;
import br.edu.ifpa.plataforma.oportunidades.dominio.Solicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, UUID> {

    /** Só a oportunidade da solicitação, sem carregá-la: para bloquear a oportunidade antes. */
    @Query("select s.oportunidadeId from Solicitacao s where s.id = :id")
    Optional<UUID> oportunidadeDa(UUID id);

    long countBySolicitanteIdAndStatus(UUID solicitanteId, StatusSolicitacao status);

    boolean existsByOportunidadeIdAndSolicitanteIdAndStatus(UUID oportunidadeId, UUID solicitanteId,
                                                            StatusSolicitacao status);

    Optional<Solicitacao> findFirstByOportunidadeIdAndSolicitanteIdOrderByCriadaEmDesc(UUID oportunidadeId,
                                                                                        UUID solicitanteId);

    List<Solicitacao> findBySolicitanteIdOrderByCriadaEmDesc(UUID solicitanteId);

    List<Solicitacao> findByOportunidadeIdOrderByCriadaEmDesc(UUID oportunidadeId);

    interface PendentesPorOportunidade {
        UUID getOportunidadeId();

        long getPendentes();
    }

    @Query("""
            select s.oportunidadeId as oportunidadeId, count(s) as pendentes from Solicitacao s
            where s.oportunidadeId in :ids and s.status = br.edu.ifpa.plataforma.oportunidades.StatusSolicitacao.PENDENTE
            group by s.oportunidadeId
            """)
    List<PendentesPorOportunidade> pendentesPorOportunidade(Collection<UUID> ids);
}
