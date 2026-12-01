package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.aplicacao.ConsultarPerfil;
import br.edu.ifpa.plataforma.perfil.aplicacao.ManterPerfil;
import br.edu.ifpa.plataforma.perfil.aplicacao.PerfilNaoEncontrado;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Todas as rotas exigem sessão (regra geral do SecurityConfig). */
@RestController
class PerfilController {

    private final ConsultarPerfil consultar;
    private final ManterPerfil manter;

    PerfilController(ConsultarPerfil consultar, ManterPerfil manter) {
        this.consultar = consultar;
        this.manter = manter;
    }

    @GetMapping("/api/v1/me/perfil")
    MeuPerfilResponse meuPerfil(Authentication autenticado) {
        return consultar.proprio(idDaSessao(autenticado))
                .map(MeuPerfilResponse::de)
                .orElseThrow(PerfilNaoEncontrado::new);
    }

    @PutMapping("/api/v1/me/perfil")
    MeuPerfilResponse salvar(@RequestBody PerfilRequest request, Authentication autenticado) {
        return MeuPerfilResponse.de(manter.salvar(idDaSessao(autenticado), request.nomeExibicao(),
                request.cursoId(), request.periodo(), request.apresentacao()));
    }

    @PutMapping("/api/v1/me/competencias")
    MeuPerfilResponse definirCompetencias(@RequestBody CompetenciasRequest request, Authentication autenticado) {
        return MeuPerfilResponse.de(manter.definirCompetencias(idDaSessao(autenticado), request.competencias()));
    }

    // O id chega como texto: um valor que não é UUID é só um perfil que não existe (404),
    // e não um pedido malformado (400).
    @GetMapping("/api/v1/perfis/{usuarioId}")
    PerfilPublicoResponse perfilDeOutraPessoa(@PathVariable String usuarioId) {
        UUID id;
        try {
            id = UUID.fromString(usuarioId);
        } catch (IllegalArgumentException e) {
            throw new PerfilNaoEncontrado();
        }
        return consultar.deOutraPessoa(id)
                .map(PerfilPublicoResponse::de)
                .orElseThrow(PerfilNaoEncontrado::new);
    }

    private static UUID idDaSessao(Authentication autenticado) {
        return UUID.fromString(autenticado.getName());
    }
}
