package br.edu.ifpa.plataforma.oportunidades.infra;

import br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe;
import br.edu.ifpa.plataforma.oportunidades.dominio.Participante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParticipanteRepository extends JpaRepository<Participante, Participante.Chave> {

    @Query("select p from Participante p where p.chave.oportunidadeId = :oportunidadeId and p.chave.usuarioId = :usuarioId")
    Optional<Participante> buscar(UUID oportunidadeId, UUID usuarioId);

    @Query("select p from Participante p where p.chave.oportunidadeId = :oportunidadeId order by p.papel, p.entrouEm")
    List<Participante> daOportunidade(UUID oportunidadeId);

    @Query("select count(p) from Participante p where p.chave.oportunidadeId = :oportunidadeId and p.papel = :papel")
    long contar(UUID oportunidadeId, PapelNaEquipe papel);

    interface MembrosPorOportunidade {
        UUID getOportunidadeId();

        long getMembros();
    }

    @Query("""
            select p.chave.oportunidadeId as oportunidadeId, count(p) as membros from Participante p
            where p.chave.oportunidadeId in :ids and p.papel = br.edu.ifpa.plataforma.oportunidades.PapelNaEquipe.MEMBRO
            group by p.chave.oportunidadeId
            """)
    List<MembrosPorOportunidade> membrosPorOportunidade(Collection<UUID> ids);
}
