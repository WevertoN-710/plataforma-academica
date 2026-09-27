package br.edu.ifpa.plataforma.identidade.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CadastroServidorRequest(
        @NotBlank @Size(max = 254) @EmailDeServidorValido String email) {
}
