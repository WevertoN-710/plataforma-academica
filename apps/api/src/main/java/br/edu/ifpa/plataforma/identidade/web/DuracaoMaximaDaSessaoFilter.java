package br.edu.ifpa.plataforma.identidade.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Invalida a sessão que passou da duração máxima, mesmo em uso. Roda depois do filtro do
 * Spring Session, que fornece a sessão, e antes do Spring Security, que assim já encontra a
 * requisição sem autenticação.
 */
@Component
@Order(DuracaoMaximaDaSessaoFilter.ORDEM)
class DuracaoMaximaDaSessaoFilter extends OncePerRequestFilter {

    static final int ORDEM = SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1;

    private final AberturaDeSessao sessoes;

    DuracaoMaximaDaSessaoFilter(AberturaDeSessao sessoes) {
        this.sessoes = sessoes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession sessao = request.getSession(false);
        if (sessao != null && sessoes.passouDaDuracaoMaxima(sessao)) {
            sessao.invalidate();
        }
        chain.doFilter(request, response);
    }
}
