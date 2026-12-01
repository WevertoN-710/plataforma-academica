package br.edu.ifpa.plataforma.oportunidades.aplicacao;

import br.edu.ifpa.plataforma.oportunidades.NovaOportunidade;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeInvalida;
import br.edu.ifpa.plataforma.oportunidades.OportunidadeNaoEncontrada;
import br.edu.ifpa.plataforma.oportunidades.dominio.Oportunidade;
import br.edu.ifpa.plataforma.oportunidades.dominio.Participante;
import br.edu.ifpa.plataforma.oportunidades.infra.OportunidadeRepository;
import br.edu.ifpa.plataforma.oportunidades.infra.ParticipanteRepository;
import br.edu.ifpa.plataforma.perfil.Perfis;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

@Service
public class ManterOportunidades {

    private final OportunidadeRepository oportunidades;
    private final ParticipanteRepository participantes;
    private final Perfis perfis;
    private final Acesso acesso;
    private final Clock relogio;

    ManterOportunidades(OportunidadeRepository oportunidades, ParticipanteRepository participantes, Perfis perfis,
                        Acesso acesso, Clock relogio) {
        this.oportunidades = oportunidades;
        this.participantes = participantes;
        this.perfis = perfis;
        this.acesso = acesso;
        this.relogio = relogio;
    }

    /**
     * Publica e põe o autor na equipe como {@code AUTOR}, na mesma transação. Só servidores
     * publicam (403 para aluno).
     *
     * @return o id da oportunidade
     * @throws OportunidadeInvalida campos fora das regras ou competência fora da taxonomia
     */
    @Transactional
    public UUID publicar(NovaOportunidade nova) {
        acesso.exigirServidor(nova.autorId());
        Set<UUID> exigidas = Oportunidade.conferirCompetencias(nova.competencias());
        if (perfis.competencias(exigidas).size() != exigidas.size()) {
            throw new OportunidadeInvalida("A lista contém uma competência que não existe.");
        }
        var agora = relogio.instant();
        Oportunidade oportunidade = oportunidades.save(Oportunidade.publicar(nova.tipo(), nova.autorId(),
                nova.titulo(), nova.descricao(), nova.vagas(), nova.inscricoesAte(), exigidas, agora));
        participantes.save(Participante.autor(oportunidade.getId(), nova.autorId(), agora));
        return oportunidade.getId();
    }

    /**
     * Encerra as inscrições. Só o autor; para os demais, a oportunidade "não existe" (404).
     * Encerrar o que já está encerrado não muda nada.
     */
    @Transactional
    public void encerrar(UUID oportunidadeId, UUID usuarioId) {
        acesso.contaAtiva(usuarioId);
        Oportunidade oportunidade = oportunidades.findById(oportunidadeId)
                .filter(encontrada -> encontrada.ehAutor(usuarioId))
                .orElseThrow(OportunidadeNaoEncontrada::new);
        oportunidade.encerrar();
    }
}
