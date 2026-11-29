package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

// Os valores chegam já em minúsculas (ADR 0023). As consultas valem para qualquer conta,
// em qualquer status.
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    // Só para aluno: com matrícula nula, o Spring Data geraria "matricula is null" e
    // encontraria qualquer servidor.
    boolean existsByMatriculaOrEmail(String matricula, String email);

    boolean existsByEmail(String email);

    Optional<Usuario> findByMatricula(String matricula);

    Optional<Usuario> findByEmail(String email);

    /** Conta do que a pessoa digitou no login ou na recuperação, em qualquer status. */
    default Optional<Usuario> buscarPorIdentificador(IdentificadorDeLogin identificador) {
        return switch (identificador.tipo()) {
            case MATRICULA -> findByMatricula(identificador.valor());
            case EMAIL -> findByEmail(identificador.valor());
            case INVALIDO -> Optional.empty();
        };
    }

    // Bloqueia a linha da conta: dois pedidos de recuperação simultâneos não deixam dois
    // links válidos, porque o segundo espera o primeiro e apaga o token dele.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAlterar(UUID id);

    // Sem passar pela versão: dois logins simultâneos da mesma conta não podem falhar por
    // concorrência. Devolve 0 se a conta deixou de estar ativa.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Usuario u set u.ultimoAcessoEm = :agora
             where u.id = :id and u.status = br.edu.ifpa.plataforma.identidade.dominio.StatusConta.ATIVA
            """)
    int registrarAcesso(UUID id, Instant agora);
}
