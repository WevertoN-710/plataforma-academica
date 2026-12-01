package br.edu.ifpa.plataforma;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ModulithTest {

    private static final String BASE = "br.edu.ifpa.plataforma.";

    private static final ApplicationModules MODULOS = ApplicationModules.of(PlataformaApplication.class);

    @Test
    void modulosRespeitamAsFronteiras() {
        MODULOS.verify();
    }

    // ADR 0025: compartilhado é a base de todos e não pode depender de nenhum módulo.
    @Test
    void compartilhadoNaoDependeDeNenhumModulo() {
        ApplicationModule compartilhado = MODULOS.getModuleByName("compartilhado").orElseThrow();

        assertThat(compartilhado.getDirectDependencies(MODULOS).uniqueModules().map(ApplicationModule::getDisplayName))
                .isEmpty();
    }

    // ADR 0025: a API pública de um módulo são os tipos do pacote raiz dele.
    @Test
    void identidadeDependeSoDaApiPublicaDeCompartilhado() {
        ApplicationModule identidade = MODULOS.getModuleByName("identidade").orElseThrow();

        assertThat(identidade.getDirectDependencies(MODULOS).stream()
                .map(dependencia -> dependencia.getTargetType().getPackageName()))
                .containsOnly("br.edu.ifpa.plataforma.compartilhado");
    }

    // Tarefa 11: perfil usa só a API pública de identidade e de compartilhado. Identidade
    // não depende de perfil: a completude do perfil chega por uma interface de identidade.
    @Test
    void perfilDependeSoDasApisPublicasDeIdentidadeECompartilhado() {
        ApplicationModule perfil = MODULOS.getModuleByName("perfil").orElseThrow();

        assertThat(perfil.getDirectDependencies(MODULOS).stream()
                .map(dependencia -> dependencia.getTargetType().getPackageName()))
                .isNotEmpty()
                .allMatch(pacote -> pacote.equals("br.edu.ifpa.plataforma.identidade")
                        || pacote.equals("br.edu.ifpa.plataforma.compartilhado"));
    }

    // Tarefa 12a: oportunidades (o genérico) usa só as APIs públicas de identidade, perfil e
    // compartilhado; pesquisa (o próprio de projeto) fica acima e usa também oportunidades.
    @Test
    void oportunidadesDependeSoDasApisPublicasDosModulosDeBaixo() {
        assertThat(pacotesDeQueDepende("oportunidades"))
                .isNotEmpty()
                .allMatch(pacote -> pacote.equals("br.edu.ifpa.plataforma.identidade")
                        || pacote.equals("br.edu.ifpa.plataforma.perfil")
                        || pacote.equals("br.edu.ifpa.plataforma.compartilhado"));
    }

    @Test
    void pesquisaDependeSoDasApisPublicasDosModulosDeBaixo() {
        assertThat(pacotesDeQueDepende("pesquisa"))
                .contains("br.edu.ifpa.plataforma.oportunidades")
                .allMatch(pacote -> pacote.equals("br.edu.ifpa.plataforma.oportunidades")
                        || pacote.equals("br.edu.ifpa.plataforma.identidade")
                        || pacote.equals("br.edu.ifpa.plataforma.perfil")
                        || pacote.equals("br.edu.ifpa.plataforma.compartilhado"));
    }

    // Ninguém de baixo enxerga os de cima: nem perfil e identidade dependem de oportunidades,
    // nem oportunidades depende de pesquisa.
    @Test
    void dependenciasSoDeCimaParaBaixo() {
        // demonstracao é um módulo do topo: nenhum outro depende dele.
        for (String modulo : List.of("compartilhado", "identidade", "perfil", "oportunidades", "pesquisa")) {
            assertThat(pacotesDosModulosDeQueDepende(modulo)).doesNotContain(BASE + "demonstracao");
        }
        for (String modulo : List.of("compartilhado", "identidade", "perfil", "oportunidades")) {
            assertThat(pacotesDosModulosDeQueDepende(modulo)).doesNotContain(BASE + "pesquisa");
        }
        for (String modulo : List.of("compartilhado", "identidade", "perfil")) {
            assertThat(pacotesDosModulosDeQueDepende(modulo)).doesNotContain(BASE + "oportunidades");
        }
    }

    private static Stream<String> pacotesDeQueDepende(String modulo) {
        return MODULOS.getModuleByName(modulo).orElseThrow().getDirectDependencies(MODULOS).stream()
                .map(dependencia -> dependencia.getTargetType().getPackageName());
    }

    private static List<String> pacotesDosModulosDeQueDepende(String modulo) {
        return MODULOS.getModuleByName(modulo).orElseThrow().getDirectDependencies(MODULOS).uniqueModules()
                .map(dependencia -> dependencia.getBasePackage().getName()).toList();
    }
}
