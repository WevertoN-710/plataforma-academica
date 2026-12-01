package br.edu.ifpa.plataforma.perfil.aplicacao;

import br.edu.ifpa.plataforma.identidade.CompletudeDoPerfil;
import br.edu.ifpa.plataforma.perfil.infra.PerfilRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Perfil completo é o que tem nome definido, e o perfil só passa a existir com ele. */
@Component
class CompletudeDoPerfilPorCadastro implements CompletudeDoPerfil {

    private final PerfilRepository perfis;

    CompletudeDoPerfilPorCadastro(PerfilRepository perfis) {
        this.perfis = perfis;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean perfilCompleto(UUID usuarioId) {
        return perfis.existsById(usuarioId);
    }
}
