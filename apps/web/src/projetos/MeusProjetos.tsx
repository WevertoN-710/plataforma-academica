import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import {
  aceitarSolicitacao,
  listarMeusProjetos,
  listarSolicitacoesRecebidas,
  NOMES_DAS_MODALIDADES,
  recusarSolicitacao,
  type MeuProjeto,
  type SolicitacaoRecebida,
} from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Esqueleto, EstadoVazio } from '../shared/ui/Estados'
import { useTitulo } from '../shared/ui/titulo'
import { CompetenciasDoProjeto, SituacaoDoProjeto } from './componentes'
import { dataLocal, iniciais, textoDasVagas } from './formatos'

/** Projetos publicados pelo servidor, cada um com as solicitações pendentes. */
export function MeusProjetos() {
  useTitulo('Meus projetos')
  const projetos = useQuery({ queryKey: ['meus-projetos'], queryFn: listarMeusProjetos })

  const pendentes = projetos.data?.reduce((total, projeto) => total + projeto.pendentes, 0) ?? 0

  return (
    <div className="pagina">
      <CabecalhoDePagina
        titulo="Meus projetos"
        sobretitulo="Servidor"
        acoes={
          <Link to="/projetos/novo" className="botao botao-principal">
            Publicar projeto
          </Link>
        }
      >
        {projetos.isSuccess && projetos.data.length > 0 ? (
          <>
            <strong>
              {pendentes === 0
                ? 'Nenhuma solicitação esperando resposta'
                : pendentes === 1
                  ? '1 solicitação esperando resposta'
                  : `${pendentes} solicitações esperando resposta`}
            </strong>{' '}
            nos projetos que você publicou.
          </>
        ) : (
          'Os projetos que você publicou e as solicitações de cada um.'
        )}
      </CabecalhoDePagina>
      <div className="pagina-corpo">
        {projetos.isPending && <Esqueleto rotulo="Carregando os seus projetos…" quantidade={2} />}
        {projetos.isError && <Aviso tipo="erro">{projetos.error.message}</Aviso>}
        {projetos.isSuccess && projetos.data.length === 0 && (
          <EstadoVazio
            titulo="Você ainda não publicou nenhum projeto."
            acao={
              <Link to="/projetos/novo" className="botao botao-principal">
                Publicar o primeiro projeto
              </Link>
            }
          >
            Publique um projeto de pesquisa ou extensão e os alunos com as competências certas vão vê-lo
            nas sugestões.
          </EstadoVazio>
        )}
        {projetos.isSuccess && projetos.data.length > 0 && (
          <ul className="lista-meus-projetos">
            {projetos.data.map((projeto) => (
              <ProjetoPublicado key={projeto.id} projeto={projeto} />
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}

function ProjetoPublicado({ projeto }: { projeto: MeuProjeto }) {
  const recebidas = useQuery({
    queryKey: ['solicitacoes-recebidas', projeto.id],
    queryFn: () => listarSolicitacoesRecebidas(projeto.id),
  })
  const pendentes = recebidas.data?.filter((solicitacao) => solicitacao.status === 'PENDENTE') ?? []
  const idDoTitulo = `projeto-${projeto.id}`

  return (
    <li className="cartao-meu-projeto">
      <p className="sobretitulo">
        {NOMES_DAS_MODALIDADES[projeto.modalidade]} · {projeto.area} ·{' '}
        {projeto.status === 'ABERTA' ? 'Inscrições abertas' : 'Inscrições encerradas'}
      </p>
      <h2 id={idDoTitulo} className="quebra-longa">
        <Link to={`/projetos/${projeto.id}`}>{projeto.titulo}</Link>
      </h2>
      <p className="vagas-do-projeto">
        <span className="numero">{textoDasVagas(projeto.vagasRestantes, projeto.vagas)}</span>
        <SituacaoDoProjeto encerrado={projeto.status === 'ENCERRADA'} vagasRestantes={projeto.vagasRestantes} />
      </p>

      <h3 className={projeto.pendentes > 0 ? 'titulo-pendentes titulo-pendentes-ativo' : 'titulo-pendentes'}>
        Solicitações pendentes ({projeto.pendentes})
      </h3>
      {recebidas.isPending && <p role="status">Carregando as solicitações…</p>}
      {recebidas.isError && <Aviso tipo="erro">{recebidas.error.message}</Aviso>}
      {recebidas.isSuccess && pendentes.length === 0 && <p className="campo-dica">Nenhuma solicitação pendente.</p>}
      {pendentes.length > 0 && (
        <ul className="lista-solicitacoes" aria-labelledby={idDoTitulo}>
          {pendentes.map((solicitacao) => (
            <Pendente key={solicitacao.id} projetoId={projeto.id} solicitacao={solicitacao} />
          ))}
        </ul>
      )}
    </li>
  )
}

function Pendente({ projetoId, solicitacao }: { projetoId: string; solicitacao: SolicitacaoRecebida }) {
  const queryClient = useQueryClient()
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const { solicitante } = solicitacao
  const nome = solicitante.nomeExibicao ?? 'Aluno sem perfil'

  async function responder(acao: (id: string) => Promise<void>) {
    setErro(null)
    setEnviando(true)
    try {
      await acao(solicitacao.id)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['solicitacoes-recebidas', projetoId] }),
        queryClient.invalidateQueries({ queryKey: ['meus-projetos'] }),
        queryClient.invalidateQueries({ queryKey: ['projeto', projetoId] }),
        queryClient.invalidateQueries({ queryKey: ['equipe', projetoId] }),
      ])
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível responder à solicitação.')
      setEnviando(false)
    }
  }

  return (
    <li className="solicitacao solicitacao-cartao">
      <div className="solicitante">
        <span className="membro-iniciais" aria-hidden="true">
          {iniciais(solicitante.nomeExibicao)}
        </span>
        <p>
          <strong className="quebra-longa">
            {solicitante.nomeExibicao ? (
              <Link to={`/perfis/${solicitante.usuarioId}`}>{nome}</Link>
            ) : (
              nome
            )}
          </strong>
          {solicitante.curso && <span className="projeto-meta"> · {solicitante.curso}</span>}
          <br />
          <span className="campo-dica">Solicitou em {dataLocal(solicitacao.criadaEm)}</span>
        </p>
      </div>
      {solicitante.competencias.length > 0 && (
        <CompetenciasDoProjeto competencias={solicitante.competencias} rotulo={`Competências de ${nome}`} />
      )}
      {solicitacao.mensagem && <p className="texto-livre citacao">{solicitacao.mensagem}</p>}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <div className="acoes acoes-lado-a-lado">
        <button
          type="button"
          className="botao botao-principal"
          disabled={enviando}
          aria-label={`Aceitar ${nome}`}
          onClick={() => responder(aceitarSolicitacao)}
        >
          Aceitar
        </button>
        <button
          type="button"
          className="botao botao-perigo"
          disabled={enviando}
          aria-label={`Recusar ${nome}`}
          onClick={() => responder(recusarSolicitacao)}
        >
          Recusar
        </button>
      </div>
    </li>
  )
}
