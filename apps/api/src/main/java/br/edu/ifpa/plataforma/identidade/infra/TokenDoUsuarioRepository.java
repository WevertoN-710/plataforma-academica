package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.TokenDoUsuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface TokenDoUsuarioRepository extends JpaRepository<TokenDoUsuario, UUID> {

    // Bloqueia a linha: duas confirmações simultâneas com o mesmo token não trocam a senha
    // duas vezes. A segunda espera a primeira e encontra o token já usado.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenDoUsuario> findByTokenHash(String tokenHash);

    /** Um token novo invalida os anteriores da mesma finalidade, usados ou não. */
    @Modifying(flushAutomatically = true)
    @Query("delete from TokenDoUsuario t where t.usuarioId = :usuarioId and t.finalidade = :finalidade")
    void removerDoUsuario(UUID usuarioId, TokenDoUsuario.Finalidade finalidade);
}
