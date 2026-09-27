package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CadastroPendenteRepository extends JpaRepository<CadastroPendente, UUID> {

    @Modifying
    @Query("delete from CadastroPendente c where c.matricula = :matricula")
    void removerPorMatricula(String matricula);

    // Bloqueia a linha: duas ativações simultâneas com o mesmo token não criam duas contas.
    // A segunda espera a primeira terminar e, com a linha já apagada, não encontra nada.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CadastroPendente> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from CadastroPendente c where c.expiraEm <= :agora")
    int removerExpirados(Instant agora);
}
