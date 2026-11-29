package br.edu.ifpa.plataforma.compartilhado;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;

@Configuration
public class SecurityConfig {

    // Bean para que o login possa trocar o token, no mesmo repositório que a cadeia usa.
    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository) throws Exception {
        var respostas = new RespostasDeSeguranca();
        http
                // Sessão em cookie: o frontend devolve o XSRF-TOKEN no cabeçalho X-XSRF-TOKEN.
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository))
                // Login e logout são endpoints próprios, no módulo identidade.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // Sem redirecionamento não há pedido a guardar; guardá-lo abriria uma sessão
                // no banco para cada visitante anônimo recusado.
                .requestCache(RequestCacheConfigurer::disable)
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(respostas)
                        .accessDeniedHandler(respostas))
                .authorizeHttpRequests(auth -> auth
                        // Só o encaminhamento interno, feito pelo servidor depois de uma falha:
                        // sem isto, um erro 500 sairia como 401. GET /error direto é outro tipo
                        // de despacho e continua na regra geral.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/cadastro/aluno").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/cadastro/servidor").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/ativacao").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/recuperacao").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/recuperacao/confirmacao").permitAll()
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
