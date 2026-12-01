package br.edu.ifpa.plataforma.oportunidades.dominio;

/**
 * Compatibilidade entre as competências de um perfil (P) e as exigidas por uma oportunidade
 * (O), pelo coeficiente de Jaccard: {@code J = |P ∩ O| / |P ∪ O|} (RF-NUC-11).
 */
public final class Compatibilidade {

    private Compatibilidade() {
    }

    /**
     * Percentual arredondado para o inteiro mais próximo; 0 se as duas listas estão vazias.
     *
     * @param emComum  |P ∩ O|
     * @param doPerfil |P|
     * @param exigidas |O|
     */
    public static int percentual(int emComum, int doPerfil, int exigidas) {
        int uniao = doPerfil + exigidas - emComum;
        if (uniao <= 0) {
            return 0;
        }
        return (int) Math.round(100.0 * emComum / uniao);
    }
}
