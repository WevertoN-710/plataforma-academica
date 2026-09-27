package br.edu.ifpa.plataforma.compartilhado;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableAsync
@EnableScheduling
public class InfraestruturaConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
