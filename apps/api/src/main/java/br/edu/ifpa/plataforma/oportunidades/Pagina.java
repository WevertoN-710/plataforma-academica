package br.edu.ifpa.plataforma.oportunidades;

import java.util.List;
import java.util.function.Function;

/** Uma página de resultados. {@code pagina} começa em 0. */
public record Pagina<T>(List<T> itens, int pagina, int totalDePaginas) {

    public <R> Pagina<R> mapear(Function<T, R> conversao) {
        return new Pagina<>(itens.stream().map(conversao).toList(), pagina, totalDePaginas);
    }
}
