package br.edu.ifpa.plataforma.pesquisa.web;

import br.edu.ifpa.plataforma.pesquisa.dominio.Modalidade;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** @param inscricoesAte último dia para solicitar (AAAA-MM-DD); nulo: sem prazo */
record ProjetoRequest(String titulo, String descricao, Modalidade modalidade, String area, String orientadorNome,
                      Integer vagas, LocalDate inscricoesAte, List<UUID> competencias) {
}
