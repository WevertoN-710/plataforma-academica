package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.CadastroPendente;
import jakarta.persistence.LockModeType;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CadastroPendenteRepository extends JpaRepository<CadastroPendente, UUID> {

    /** Índices da V2 que permitem um só pedido pendente por e-mail e por matrícula. */
    Set<String> INDICES_DE_PEDIDO_UNICO = Set.of("ux_cadastro_pendente_email", "ux_cadastro_pendente_matricula");

    // O e-mail identifica o pedido nos dois tipos: para o aluno, ele sai da matrícula.
    @Modifying
    @Query("delete from CadastroPendente c where c.email = :email")
    void removerPorEmail(String email);

    // Bloqueia a linha: duas ativações simultâneas com o mesmo token não criam duas contas.
    // A segunda espera a primeira terminar e, com a linha já apagada, não encontra nada.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CadastroPendente> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from CadastroPendente c where c.expiraEm <= :agora")
    int removerExpirados(Instant agora);

    /** A falha veio de outro pedido pendente, gravado ao mesmo tempo, para o mesmo e-mail ou matrícula. */
    static boolean pedidoDuplicado(DataIntegrityViolationException e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacao) {
                return INDICES_DE_PEDIDO_UNICO.contains(violacao.getConstraintName());
            }
        }
        return false;
    }
}
