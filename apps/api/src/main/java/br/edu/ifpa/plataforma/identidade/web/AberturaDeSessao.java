package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.ContaAtiva;
import br.edu.ifpa.plataforma.identidade.aplicacao.SessaoProperties;
import br.edu.ifpa.plataforma.identidade.dominio.Papel;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Único lugar que cria uma sessão autenticada. Chamado só com o login concluído: o estado
 * intermediário do segundo fator (S3) não passa por aqui.
 */
@Component
class AberturaDeSessao {

    private static final String LOGIN_EM = AberturaDeSessao.class.getName() + ".LOGIN_EM";

    private final HttpSessionSecurityContextRepository contextos = new HttpSessionSecurityContextRepository();
    private final CsrfTokenRepository csrf;
    private final SessaoProperties config;
    private final Clock clock;

    AberturaDeSessao(CsrfTokenRepository csrf, SessaoProperties config, Clock clock) {
        this.csrf = csrf;
        this.config = config;
        this.clock = clock;
    }

    void abrir(ContaAtiva conta, HttpServletRequest request, HttpServletResponse response) {
        // Sessão nova, e não a anterior com outro identificador: protege contra fixação e não
        // deixa nada de um login anterior passar para este.
        HttpSession anterior = request.getSession(false);
        if (anterior != null) {
            anterior.invalidate();
        }
        HttpSession sessao = request.getSession(true);
        Duration inatividade = conta.temPapelElevado() ? config.inatividadeElevada() : config.inatividade();
        sessao.setMaxInactiveInterval((int) inatividade.toSeconds());
        sessao.setAttribute(LOGIN_EM, clock.millis());

        // O principal é só o id: a sessão não guarda senha, hash, matrícula nem e-mail.
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                conta.id().toString(), null, autoridades(conta)));
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, request, response);

        // Token CSRF novo, para que um conhecido antes do login não valha depois dele.
        csrf.saveToken(csrf.generateToken(request), request, response);
    }

    /** Sessão sem horário de login não foi aberta por aqui: tratada como vencida. */
    boolean passouDaDuracaoMaxima(HttpSession sessao) {
        if (!(sessao.getAttribute(LOGIN_EM) instanceof Long loginEm)) {
            return true;
        }
        return !clock.instant().isBefore(Instant.ofEpochMilli(loginEm).plus(config.duracaoMaxima()));
    }

    private static Set<GrantedAuthority> autoridades(ContaAtiva conta) {
        var autoridades = new LinkedHashSet<GrantedAuthority>();
        autoridades.add(new SimpleGrantedAuthority("ROLE_" + conta.tipoConta()));
        for (Papel papel : conta.papeis()) {
            // ROLE_SERVIDOR vem do tipo da conta, não do papel.
            if (papel != Papel.SERVIDOR) {
                autoridades.add(new SimpleGrantedAuthority("ROLE_" + papel));
            }
        }
        return autoridades;
    }
}
