package br.edu.ifpa.plataforma.demonstracao.aplicacao;

import br.edu.ifpa.plataforma.identidade.ContasDeDemonstracao;
import br.edu.ifpa.plataforma.oportunidades.Oportunidades;
import br.edu.ifpa.plataforma.perfil.PerfisDeDemonstracao;
import br.edu.ifpa.plataforma.pesquisa.ProjetosDeDemonstracao;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** O carregador se recusa a rodar fora do ambiente local ou num banco que já tem contas. */
class CargaRecusadaTest {

    private final ContasDeDemonstracao contas = mock(ContasDeDemonstracao.class);
    private final PerfisDeDemonstracao perfis = mock(PerfisDeDemonstracao.class);
    private final ProjetosDeDemonstracao projetos = mock(ProjetosDeDemonstracao.class);
    private final Oportunidades oportunidades = mock(Oportunidades.class);
    private final TransactionTemplate transacao = mock(TransactionTemplate.class);

    @Test
    void semOPerfilDevRecusaSemTocarNoBanco() {
        var ambiente = new MockEnvironment().withProperty("DEMO_SENHA", "uma senha qualquer de teste");
        ambiente.setActiveProfiles("demo");

        assertThatThrownBy(() -> carga(ambiente).carregar())
                .isInstanceOf(CargaRecusada.class).hasMessageContaining("perfil dev");
        verifyNoInteractions(contas, perfis, projetos, oportunidades, transacao);
    }

    @Test
    void semDemoSenhaRecusa() {
        var ambiente = new MockEnvironment();
        ambiente.setActiveProfiles("demo", "dev");

        assertThatThrownBy(() -> carga(ambiente).carregar())
                .isInstanceOf(CargaRecusada.class).hasMessageContaining("DEMO_SENHA");
        verifyNoInteractions(contas, perfis, projetos, oportunidades, transacao);
    }

    @Test
    void bancoComContasRecusaSemCriarNada() {
        var ambiente = new MockEnvironment().withProperty("DEMO_SENHA", "uma senha qualquer de teste");
        ambiente.setActiveProfiles("demo", "dev");
        when(contas.existeAlgumaConta()).thenReturn(true);

        assertThatThrownBy(() -> carga(ambiente).carregar())
                .isInstanceOf(CargaRecusada.class).hasMessageContaining("já tem contas");
        verify(contas).existeAlgumaConta();
        verifyNoInteractions(perfis, projetos, oportunidades, transacao);
    }

    private CargaDeDemonstracao carga(MockEnvironment ambiente) {
        return new CargaDeDemonstracao(ambiente, contas, perfis, projetos, oportunidades, transacao,
                Clock.systemUTC());
    }
}
