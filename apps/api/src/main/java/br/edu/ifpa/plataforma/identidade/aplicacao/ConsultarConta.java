package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.dominio.StatusConta;
import br.edu.ifpa.plataforma.identidade.infra.PapelUsuarioRepository;
import br.edu.ifpa.plataforma.identidade.infra.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class ConsultarConta {

    private final UsuarioRepository usuarios;
    private final PapelUsuarioRepository papeis;

    ConsultarConta(UsuarioRepository usuarios, PapelUsuarioRepository papeis) {
        this.usuarios = usuarios;
        this.papeis = papeis;
    }

    /** Vazio se a conta não existe ou não está ativa. */
    @Transactional(readOnly = true)
    public Optional<ContaAtiva> executar(UUID usuarioId) {
        return usuarios.findById(usuarioId)
                .filter(usuario -> usuario.getStatus() == StatusConta.ATIVA)
                .map(usuario -> ContaAtiva.de(usuario, papeis.findByUsuarioIdAndRevogadoEmIsNull(usuarioId)));
    }
}
