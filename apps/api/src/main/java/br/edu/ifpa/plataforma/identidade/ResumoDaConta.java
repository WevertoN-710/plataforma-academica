package br.edu.ifpa.plataforma.identidade;

import java.util.UUID;

/** Conta ativa vista de fora do módulo: só o necessário, sem matrícula nem e-mail. */
public record ResumoDaConta(UUID id, boolean aluno) {
}
