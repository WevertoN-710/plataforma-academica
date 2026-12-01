import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import { cancelarSolicitacao, listarMinhasSolicitacoes, type MinhaSolicitacao } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { useTitulo } from '../shared/ui/titulo'
import { Situacao } from './componentes'
import { dataLocal } from './formatos'

/** As solicitações do aluno, com a situação de cada uma; as pendentes podem ser canceladas. */
export function MinhasSolicitacoes() {
  useTitulo('Minhas solicitações')
  const solicitacoes = useQuery({ queryKey: ['minhas-solicitacoes'], queryFn: listarMinhasSolicitacoes })

  return (
    <section className="cartao cartao-largo">
      <h1>Minhas solicitações</h1>
      {solicitacoes.isPending && <p role="status">Carregando…</p>}
      {solicitacoes.isError && <Aviso tipo="erro">{solicitacoes.error.message}</Aviso>}
      {solicitacoes.isSuccess && solicitacoes.data.length === 0 && (
        <p>
          Você ainda não solicitou ingresso em nenhum projeto. <Link to="/projetos">Ver os projetos</Link>
        </p>
      )}
      {solicitacoes.isSuccess && solicitacoes.data.length > 0 && (
        <ul className="lista-solicitacoes">
          {solicitacoes.data.map((solicitacao) => (
            <Item key={solicitacao.id} solicitacao={solicitacao} />
          ))}
        </ul>
      )}
    </section>
  )
}

function Item({ solicitacao }: { solicitacao: MinhaSolicitacao }) {
  const queryClient = useQueryClient()
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const { oportunidade } = solicitacao

  async function cancelar() {
    setErro(null)
    setEnviando(true)
    try {
      await cancelarSolicitacao(solicitacao.id)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['minhas-solicitacoes'] }),
        queryClient.invalidateQueries({ queryKey: ['projeto', oportunidade.id] }),
      ])
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível cancelar a solicitação.')
      setEnviando(false)
    }
  }

  return (
    <li className="solicitacao">
      <p>
        <strong className="quebra-longa">
          <Link to={`/projetos/${oportunidade.id}`}>{oportunidade.titulo}</Link>
        </strong>
        <br />
        <Situacao status={solicitacao.status} />{' '}
        <span className="campo-dica">Solicitada em {dataLocal(solicitacao.criadaEm)}</span>
      </p>
      {solicitacao.status === 'ACEITA' && (
        <p className="campo-dica">Você faz parte da equipe. O contato de todos está na página do projeto.</p>
      )}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      {solicitacao.status === 'PENDENTE' && (
        <button
          type="button"
          className="botao botao-secundario"
          disabled={enviando}
          aria-label={`Cancelar a solicitação para ${oportunidade.titulo}`}
          onClick={cancelar}
        >
          Cancelar solicitação
        </button>
      )}
    </li>
  )
}
