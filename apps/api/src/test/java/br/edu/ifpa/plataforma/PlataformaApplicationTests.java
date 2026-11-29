package br.edu.ifpa.plataforma;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.ClassUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PlataformaApplicationTests {

	@Autowired
	JdbcClient jdbc;

	@Autowired
	Environment ambiente;

	@Test
	void contextLoads() {
	}

	// ADR 0025: módulos se comunicam por chamada direta; não há registro persistente de eventos.
	@Test
	void sobeSemORegistroDeEventosDoModulith() {
		assertThat(ClassUtils.isPresent("org.springframework.modulith.events.core.EventPublicationRegistry", null))
				.isFalse();
		Integer tabelas = jdbc.sql("select count(*) from information_schema.tables where table_name = 'event_publication'")
				.query(Integer.class).single();
		assertThat(tabelas).isZero();
	}

	// Com initialize-schema em never, só a migração pode ter criado as tabelas.
	@Test
	void tabelasDeSessaoVemDaMigracao() {
		assertThat(ambiente.getProperty("spring.session.jdbc.initialize-schema")).isEqualTo("never");
		assertThat(jdbc.sql("select script from flyway_schema_history where version = '4' and success")
				.query(String.class).single()).isEqualTo("V4__sessao.sql");
		assertThat(jdbc.sql("select table_name from information_schema.tables where table_name like 'spring_session%'")
				.query(String.class).list())
				.containsExactlyInAnyOrder("spring_session", "spring_session_attributes");
	}

	@Test
	void migracaoDeSessaoEhIgualAoScriptDaBiblioteca() throws IOException {
		assertThat(comandos("db/migration/V4__sessao.sql"))
				.isEqualTo(comandos("org/springframework/session/jdbc/schema-postgresql.sql"));
	}

	private static String comandos(String recurso) throws IOException {
		return new ClassPathResource(recurso).getContentAsString(StandardCharsets.UTF_8)
				.replaceAll("(?m)^--.*$", "").replaceAll("\\s+", " ").strip();
	}

}
