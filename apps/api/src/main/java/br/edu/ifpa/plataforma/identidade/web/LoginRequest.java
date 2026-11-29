package br.edu.ifpa.plataforma.identidade.web;

// Sem validação de formato aqui: qualquer identificador fora do padrão tem a mesma resposta
// de credencial incorreta.
record LoginRequest(String identificador, String senha) {

    @Override
    public String toString() {
        return "LoginRequest[***]";
    }
}
