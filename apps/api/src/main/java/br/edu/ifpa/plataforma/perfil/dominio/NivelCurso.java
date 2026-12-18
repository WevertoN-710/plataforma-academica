package br.edu.ifpa.plataforma.perfil.dominio;

public enum NivelCurso {
    TECNICO_INTEGRADO("Técnico Integrado"),
    TECNICO_SUBSEQUENTE("Técnico Subsequente"),
    SUPERIOR("Superior");

    private final String rotulo;

    NivelCurso(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
