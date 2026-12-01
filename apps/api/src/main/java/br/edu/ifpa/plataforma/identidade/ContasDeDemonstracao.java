package br.edu.ifpa.plataforma.identidade;

import br.edu.ifpa.plataforma.identidade.aplicacao.CadastroProperties;
import br.edu.ifpa.plataforma.identidade.aplicacao.PoliticaDeSenha;
import br.edu.ifpa.plataforma.identidade.dominio.EmailDeServidor;
import br.edu.ifpa.plataforma.identidade.dominio.Matricula;
import br.edu.ifpa.plataforma.identidade.dominio.PapelUsuario;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import br.edu.ifpa.plataforma.identidade.infra.PapelUsuarioRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.UUID;

/**
 * Criação de contas já ativas, sem o e-mail de ativação, para a carga de demonstração
 * (tarefa 13). <b>Só existe com os perfis {@code demo} e {@code dev} ativos juntos</b>: em
 * qualquer outro ambiente o bean não é criado e nenhum módulo consegue chamá-lo.
 *
 * <p>Aplica as mesmas regras da ativação: formato da matrícula e do e-mail, política de
 * senha e o mesmo {@link PasswordEncoder}.
 */
@Service
@Profile("demo & dev")
public class ContasDeDemonstracao {

    private final UsuarioRepository usuarios;
    private final PapelUsuarioRepository papeis;
    private final PoliticaDeSenha politica;
    private final PasswordEncoder encoder;
    private final CadastroProperties config;
    private final Clock relogio;

    ContasDeDemonstracao(UsuarioRepository usuarios, PapelUsuarioRepository papeis, PoliticaDeSenha politica,
                         PasswordEncoder encoder, CadastroProperties config, Clock relogio) {
        this.usuarios = usuarios;
        this.papeis = papeis;
        this.politica = politica;
        this.encoder = encoder;
        this.config = config;
        this.relogio = relogio;
    }

    /** Se existe qualquer conta, em qualquer situação. */
    @Transactional(readOnly = true)
    public boolean existeAlgumaConta() {
        return usuarios.count() > 0;
    }

    @Transactional
    public UUID criarAluno(String matricula, String senha) {
        var valida = Matricula.de(matricula, config.padraoDaMatricula(), Year.now(relogio));
        politica.validar(senha, valida.valor(), valida.emailInstitucional());
        return usuarios.save(Usuario.alunoAtivo(valida, encoder.encode(senha), relogio.instant())).getId();
    }

    @Transactional
    public UUID criarServidor(String email, String senha) {
        var valido = EmailDeServidor.de(email, config.dominioServidor());
        politica.validar(senha, null, valido.valor());
        var servidor = usuarios.save(Usuario.servidorAtivo(valido, encoder.encode(senha), relogio.instant()));
        papeis.save(PapelUsuario.servidorNaAtivacao(servidor.getId(), relogio.instant()));
        return servidor.getId();
    }
}
