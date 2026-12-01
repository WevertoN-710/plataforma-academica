package br.edu.ifpa.plataforma.identidade.web;

import br.edu.ifpa.plataforma.identidade.aplicacao.ContaAtiva;
import br.edu.ifpa.plataforma.identidade.dominio.Papel;
import br.edu.ifpa.plataforma.identidade.dominio.TipoConta;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Set;
import java.util.UUID;

/** Aluno é identificado pela matrícula; servidor, pelo e-mail. O outro campo não aparece. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record MeResponse(UUID id, TipoConta tipoConta, Set<Papel> papeis, String matricula, String email,
                  boolean perfilCompleto) {

    static MeResponse de(ContaAtiva conta, boolean perfilCompleto) {
        boolean aluno = conta.tipoConta() == TipoConta.ALUNO;
        return new MeResponse(conta.id(), conta.tipoConta(), conta.papeis(),
                aluno ? conta.matricula() : null,
                aluno ? null : conta.email(),
                perfilCompleto);
    }
}
