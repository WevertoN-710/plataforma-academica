package br.edu.ifpa.plataforma.identidade.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CadastroAlunoRequest(
        @NotBlank @Size(max = 64) @MatriculaValida String matricula) {
}
