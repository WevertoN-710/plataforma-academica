package br.edu.ifpa.plataforma.perfil.web;

import java.util.UUID;

/** Campos editáveis do próprio perfil. As regras são conferidas no domínio. */
record PerfilRequest(String nomeExibicao, UUID cursoId, String periodo, String apresentacao) {
}
