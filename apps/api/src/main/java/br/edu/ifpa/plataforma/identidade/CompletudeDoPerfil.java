package br.edu.ifpa.plataforma.identidade;

import java.util.UUID;

/**
 * Se a conta já tem perfil completo, informado em {@code GET /me} e no login. Implementada
 * pelo módulo perfil: assim o perfil depende de identidade, e identidade não depende do
 * perfil, sem ciclo entre os dois.
 */
public interface CompletudeDoPerfil {

    boolean perfilCompleto(UUID usuarioId);
}
