package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.identidade.dominio.IdentificadorDeLogin;
import br.edu.ifpa.plataforma.identidade.dominio.StatusConta;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Carrega a conta para conferir a senha. O nome devolvido é o id do usuário.
 *
 * <p>Conta que não está ativa é tratada como inexistente: o provedor do Spring Security
 * recusaria uma conta desabilitada sem calcular o hash, e o tempo denunciaria que ela existe
 * (RNF-SEG-21). Pelo mesmo motivo, os papéis são lidos só depois da senha conferida.
 */
@Component
class UsuariosParaLogin implements UserDetailsService {

    private final UsuarioRepository usuarios;

    UsuariosParaLogin(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public UserDetails loadUserByUsername(String informado) {
        return buscar(IdentificadorDeLogin.de(informado))
                .filter(usuario -> usuario.getStatus() == StatusConta.ATIVA)
                .map(usuario -> User.withUsername(usuario.getId().toString())
                        .password(usuario.getSenhaHash())
                        .roles(usuario.getTipoConta().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Conta inexistente ou não ativa"));
    }

    private Optional<Usuario> buscar(IdentificadorDeLogin identificador) {
        return switch (identificador.tipo()) {
            case MATRICULA -> usuarios.findByMatricula(identificador.valor());
            case EMAIL -> usuarios.findByEmail(identificador.valor());
            case INVALIDO -> Optional.empty();
        };
    }
}
