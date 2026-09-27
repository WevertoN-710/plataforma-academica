package br.edu.ifpa.plataforma.compartilhado;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // Sessão em cookie: o frontend devolve o XSRF-TOKEN no cabeçalho X-XSRF-TOKEN.
                .csrf(csrf -> csrf.spa())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/cadastro/aluno").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/cadastro/servidor").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/ativacao").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    // Argon2id com a configuração mínima recomendada pela OWASP (Password Storage Cheat
    // Sheet): 19 MiB de memória, 2 iterações, paralelismo 1. Sal de 16 bytes e hash de 32.
    // Hashes gerados com outros parâmetros continuam sendo verificados, porque os
    // parâmetros ficam gravados no próprio hash.
    @Bean
    PasswordEncoder passwordEncoder() {
        int salBytes = 16;
        int hashBytes = 32;
        int paralelismo = 1;
        int memoriaKib = 19 * 1024;
        int iteracoes = 2;
        return new Argon2PasswordEncoder(salBytes, hashBytes, paralelismo, memoriaKib, iteracoes);
    }
}
