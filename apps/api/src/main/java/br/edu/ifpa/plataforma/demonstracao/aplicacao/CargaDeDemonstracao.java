package br.edu.ifpa.plataforma.demonstracao.aplicacao;

import br.edu.ifpa.plataforma.identidade.ContasDeDemonstracao;
import br.edu.ifpa.plataforma.oportunidades.Oportunidades;
import br.edu.ifpa.plataforma.perfil.PerfisDeDemonstracao;
import br.edu.ifpa.plataforma.pesquisa.ProjetosDeDemonstracao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Carga de demonstração do SIEPEX (tarefa 13), ao iniciar a aplicação com os perfis
 * {@code demo,dev}. Cria tudo pelos casos de uso dos módulos, numa única transação.
 *
 * <p>Só existe com {@code demo} e {@code dev} ativos juntos. Ainda assim, confere o perfil
 * {@code dev} de novo (segunda barreira) e recusa rodar, impedindo a aplicação de subir, se
 * a variável de ambiente {@code DEMO_SENHA} não estiver definida ou se o banco já tiver
 * contas. A senha nunca é escrita no código nem no log.
 */
@Component
@Profile("demo & dev")
public class CargaDeDemonstracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaDeDemonstracao.class);

    private final Environment ambiente;
    private final ContasDeDemonstracao contas;
    private final PerfisDeDemonstracao perfis;
    private final ProjetosDeDemonstracao projetos;
    private final Oportunidades oportunidades;
    private final TransactionTemplate transacao;
    private final Clock relogio;

    CargaDeDemonstracao(Environment ambiente, ContasDeDemonstracao contas, PerfisDeDemonstracao perfis,
                        ProjetosDeDemonstracao projetos, Oportunidades oportunidades, TransactionTemplate transacao,
                        Clock relogio) {
        this.ambiente = ambiente;
        this.contas = contas;
        this.perfis = perfis;
        this.projetos = projetos;
        this.oportunidades = oportunidades;
        this.transacao = transacao;
        this.relogio = relogio;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        carregar();
    }

    /** @throws CargaRecusada ambiente ou banco impróprios; nada é gravado */
    public void carregar() {
        if (!ambiente.matchesProfiles("dev")) {
            throw new CargaRecusada("A carga de demonstração só roda com o perfil dev ativo junto (demo,dev).");
        }
        String senha = ambiente.getProperty("DEMO_SENHA");
        if (senha == null || senha.isBlank()) {
            throw new CargaRecusada("Defina a variável de ambiente DEMO_SENHA com a senha de demonstração.");
        }
        if (contas.existeAlgumaConta()) {
            throw new CargaRecusada("O banco já tem contas. Recrie o banco antes da carga (docs/siepex/README.md).");
        }
        transacao.executeWithoutResult(estado -> carregarDados(senha));
        log.info("Carga de demonstração concluída: {} servidores, {} alunos, {} projetos, {} solicitações.",
                DadosDeDemonstracao.SERVIDORES.size(), DadosDeDemonstracao.ALUNOS.size(),
                DadosDeDemonstracao.PROJETOS.size(), DadosDeDemonstracao.SOLICITACOES.size());
    }

    private void carregarDados(String senha) {
        Map<String, UUID> pessoas = new HashMap<>();
        Map<String, String> nomes = new HashMap<>();
        for (var servidor : DadosDeDemonstracao.SERVIDORES) {
            UUID id = contas.criarServidor(servidor.email(), senha);
            perfis.criar(id, servidor.nome(), null, null, servidor.apresentacao(), servidor.competencias());
            pessoas.put(servidor.chave(), id);
            nomes.put(servidor.chave(), servidor.nome());
        }
        for (var aluno : DadosDeDemonstracao.ALUNOS) {
            UUID id = contas.criarAluno(aluno.matricula(), senha);
            perfis.criar(id, aluno.nome(), aluno.curso(), aluno.periodo(), null, aluno.competencias());
            pessoas.put(aluno.chave(), id);
        }

        LocalDate hoje = LocalDate.now(relogio);
        Map<String, UUID> publicados = new HashMap<>();
        Map<String, UUID> autores = new HashMap<>();
        for (var projeto : DadosDeDemonstracao.PROJETOS) {
            UUID autor = pessoas.get(projeto.autor());
            UUID id = projetos.publicar(autor, projeto.titulo(), projeto.descricao(), projeto.extensao(),
                    projeto.area(), projeto.extensao() ? null : nomes.get(projeto.autor()), projeto.vagas(),
                    projeto.prazo() == null ? null : hoje.plusDays(projeto.prazo()),
                    perfis.competencias(projeto.competencias()));
            publicados.put(projeto.chave(), id);
            autores.put(projeto.chave(), autor);
        }

        for (var solicitacao : DadosDeDemonstracao.SOLICITACOES) {
            UUID id = projetos.solicitar(publicados.get(solicitacao.projeto()), pessoas.get(solicitacao.aluno()),
                    solicitacao.mensagem());
            UUID autor = autores.get(solicitacao.projeto());
            switch (solicitacao.desfecho()) {
                case ACEITA -> oportunidades.aceitar(id, autor);
                case RECUSADA -> oportunidades.recusar(id, autor);
                case PENDENTE -> {
                }
            }
        }

        // Por último: um projeto encerrado não recebe solicitações.
        for (var projeto : DadosDeDemonstracao.PROJETOS) {
            if (projeto.encerrado()) {
                projetos.encerrar(publicados.get(projeto.chave()), autores.get(projeto.chave()));
            }
        }
    }
}
