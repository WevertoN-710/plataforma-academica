package br.edu.ifpa.plataforma.identidade.web;

// Sem validação de formato aqui: token ausente cai no 400 genérico e senha fora da
// política no 422, na ordem que o caso de uso define.
record ConfirmacaoDeRecuperacaoRequest(String token, String novaSenha) {
    @Override
    public String toString() {
        return "ConfirmacaoDeRecuperacaoRequest[***]";
    }
}
