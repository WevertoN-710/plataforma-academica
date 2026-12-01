package br.edu.ifpa.plataforma.oportunidades;

/** Oportunidade publicada pela pessoa, com o número de solicitações pendentes. */
public record OportunidadeDoAutor(ResumoDaOportunidade oportunidade, long pendentes) {
}
