package br.edu.ifpa.plataforma.identidade.aplicacao;

import br.edu.ifpa.plataforma.identidade.dominio.Papel;
import br.edu.ifpa.plataforma.identidade.dominio.PapelUsuario;
import br.edu.ifpa.plataforma.identidade.dominio.TipoConta;
import br.edu.ifpa.plataforma.identidade.dominio.Usuario;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Conta ativa e seus papéis não revogados.
 *
 * @param matricula nula para servidor
 */
public record ContaAtiva(UUID id, TipoConta tipoConta, String matricula, String email, Set<Papel> papeis) {

    static ContaAtiva de(Usuario usuario, Collection<PapelUsuario> concedidos) {
        var papeis = EnumSet.noneOf(Papel.class);
        concedidos.forEach(concedido -> papeis.add(concedido.getPapel()));
        return new ContaAtiva(usuario.getId(), usuario.getTipoConta(), usuario.getMatricula(),
                usuario.getEmail(), papeis);
    }

    /** Coordenação ou administração. */
    public boolean temPapelElevado() {
        return papeis.contains(Papel.COORDENACAO) || papeis.contains(Papel.ADMIN);
    }
}
