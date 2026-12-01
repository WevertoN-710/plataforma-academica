package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.identidade.aplicacao.ConsultarConta;
import br.edu.ifpa.plataforma.identidade.dominio.TipoConta;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/** API pública de identidade para os outros módulos (ADR 0025): o que eles podem saber de uma conta. */
@Service
public class Contas {

    private final ConsultarConta consultarConta;

    Contas(ConsultarConta consultarConta) {
        this.consultarConta = consultarConta;
    }

    /** Vazio se a conta não existe ou não está ativa. Nunca expõe matrícula nem e-mail. */
    public Optional<ResumoDaConta> ativa(UUID usuarioId) {
        return consultarConta.executar(usuarioId)
                .map(conta -> new ResumoDaConta(conta.id(), conta.tipoConta() == TipoConta.ALUNO));
    }

    /**
     * E-mail institucional de uma conta ativa; vazio se a conta não está ativa.
     *
     * <p><b>Dado de contato.</b> Só pode ser chamado depois de o chamador verificar que quem
     * pede tem direito ao contato. Hoje o único uso autorizado é a consulta de equipe
     * ({@code ConsultarEquipe}, em {@code oportunidades}), que confere antes que quem pede
     * participa da oportunidade (RN-15). Qualquer novo uso exige revisão (ADR 0025, seção 6).
     */
    public Optional<String> emailInstitucional(UUID usuarioId) {
        return consultarConta.executar(usuarioId).map(conta -> conta.email());
    }
}
