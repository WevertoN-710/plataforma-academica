package br.edu.ifpa.plataforma.identidade.web;

// Sem validação de formato: qualquer identificador tem a mesma resposta (RN-03).
record SolicitacaoDeRecuperacaoRequest(String identificador) {
    @Override
    public String toString() {
        return "SolicitacaoDeRecuperacaoRequest[***]";
    }
}
