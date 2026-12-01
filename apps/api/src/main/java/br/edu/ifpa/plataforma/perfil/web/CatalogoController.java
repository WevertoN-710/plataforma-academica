package br.edu.ifpa.plataforma.perfil.web;

import br.edu.ifpa.plataforma.perfil.aplicacao.ConsultarCatalogo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class CatalogoController {

    private final ConsultarCatalogo catalogo;

    CatalogoController(ConsultarCatalogo catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/api/v1/cursos")
    List<CursoResponse> cursos() {
        return catalogo.cursos().stream().map(CursoResponse::de).toList();
    }

    /** No máximo 50 competências no total, agrupadas por área. */
    @GetMapping("/api/v1/competencias")
    List<AreaDeCompetenciasResponse> competencias(@RequestParam(required = false) String busca) {
        return AreaDeCompetenciasResponse.agrupar(catalogo.buscarCompetencias(busca));
    }
}
