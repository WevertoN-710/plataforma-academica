package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.identidade.Contas;
import br.edu.ifpa.plataforma.oportunidades.MembroDaEquipe;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.dominio.Participante;
import br.edu.ifpa.plataforma.oportunidades.infra.ParticipanteRepository;
import br.edu.ifpa.plataforma.perfil.Perfis;
import br.edu.ifpa.plataforma.perfil.ResumoDoPerfil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ConsultarEquipe {

    private final ParticipanteRepository participantes;
    private final Perfis perfis;
    private final Contas contas;
    private final Acesso acesso;

    ConsultarEquipe(ParticipanteRepository participantes, Perfis perfis, Contas contas, Acesso acesso) {
        this.participantes = participantes;
        this.perfis = perfis;
        this.contas = contas;
        this.acesso = acesso;
    }

    /**
     * A equipe, com o e-mail institucional de cada um, só para quem participa (RN-15). Para
     * os demais, a oportunidade "não existe" (404). O autor vem primeiro.
     */
    @Transactional(readOnly = true)
    public List<MembroDaEquipe> equipe(UUID oportunidadeId, UUID usuarioId) {
        acesso.contaAtiva(usuarioId);
        List<Participante> equipe = participantes.daOportunidade(oportunidadeId);
        if (equipe.stream().noneMatch(participante -> participante.getUsuarioId().equals(usuarioId))) {
            throw new OportunidadeNaoEncontrada();
        }
        Map<UUID, ResumoDoPerfil> perfisDaEquipe = perfis.resumos(
                equipe.stream().map(Participante::getUsuarioId).toList());
        return equipe.stream().map(participante -> {
            ResumoDoPerfil perfil = perfisDaEquipe.get(participante.getUsuarioId());
            return new MembroDaEquipe(participante.getUsuarioId(), perfil == null ? null : perfil.nomeExibicao(),
                    participante.getPapel(), contas.emailInstitucional(participante.getUsuarioId()).orElse(null),
                    participante.getEntrouEm());
        }).toList();
    }
}
