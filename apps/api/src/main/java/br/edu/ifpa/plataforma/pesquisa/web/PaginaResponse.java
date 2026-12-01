package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.oportunidades.Pagina;

import java.util.List;
import java.util.function.Function;

/** Uma página de resultados; {@code pagina} começa em 0. */
record PaginaResponse<T>(List<T> itens, int pagina, int totalDePaginas) {

    static <O, T> PaginaResponse<T> de(Pagina<O> pagina, Function<O, T> conversao) {
        return new PaginaResponse<>(pagina.itens().stream().map(conversao).toList(), pagina.pagina(),
                pagina.totalDePaginas());
    }
}
