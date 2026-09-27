package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ContasExistentes {

    private final JdbcClient jdbc;

    ContasExistentes(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Qualquer conta, em qualquer status, com essa matrícula ou com o e-mail derivado dela. */
    public boolean existeComMatriculaOuEmail(Matricula matricula) {
        return jdbc.sql("""
                        select exists(
                            select 1 from identidade.usuario
                             where matricula = :matricula or email = :email)
                        """)
                .param("matricula", matricula.valor())
                .param("email", matricula.emailInstitucional())
                .query(Boolean.class)
                .single();
    }
}
