package br.edu.ifpa.plataforma;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import static org.assertj.core.api.Assertions.assertThat;

class ModulithTest {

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
}
