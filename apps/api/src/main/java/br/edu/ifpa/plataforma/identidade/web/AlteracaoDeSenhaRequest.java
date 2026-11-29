package br.edu.ifpa.plataforma.identidade.web;

record AlteracaoDeSenhaRequest(String senhaAtual, String novaSenha) {
    @Override
    public String toString() {
        return "AlteracaoDeSenhaRequest[***]";
    }
}
