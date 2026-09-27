package br.edu.ifpa.plataforma.compartilhado;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.time.Clock;

@Configuration
@EnableAsync
public class InfraestruturaConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
