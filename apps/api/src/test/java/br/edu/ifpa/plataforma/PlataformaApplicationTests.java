package br.edu.ifpa.plataforma;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.ClassUtils;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PlataformaApplicationTests {

	@Autowired
	JdbcClient jdbc;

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

}
