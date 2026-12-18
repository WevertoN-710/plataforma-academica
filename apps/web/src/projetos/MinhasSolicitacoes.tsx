import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import { cancelarSolicitacao, listarMinhasSolicitacoes, type MinhaSolicitacao } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Esqueleto, EstadoVazio } from '../shared/ui/Estados'
import { useTitulo } from '../shared/ui/titulo'
import { Situacao } from './componentes'
import { dataLocal } from './formatos'

/** As solicitações do aluno, com a situação de cada uma; as pendentes podem ser canceladas. */
export function MinhasSolicitacoes() {
  useTitulo('Minhas solicitações')
  const solicitacoes = useQuery({ queryKey: ['minhas-solicitacoes'], queryFn: listarMinhasSolicitacoes })

  return (
    <div className="pagina">
      <CabecalhoDePagina titulo="Minhas solicitações" sobretitulo="Aluno">
        Os projetos em que você pediu para entrar e a resposta de cada um.
      </CabecalhoDePagina>
      <div className="pagina-corpo pagina-corpo-duas-colunas">
        <section aria-label="Solicitações">
          {solicitacoes.isPending && <Esqueleto rotulo="Carregando as suas solicitações…" quantidade={2} />}
          {solicitacoes.isError && <Aviso tipo="erro">{solicitacoes.error.message}</Aviso>}
          {solicitacoes.isSuccess && solicitacoes.data.length === 0 && (
            <EstadoVazio
              titulo="Você ainda não solicitou ingresso em nenhum projeto."
              acao={
                <Link to="/" className="botao botao-principal">
                  Ver as sugestões para você
                </Link>
              }
            >
              Escolha um projeto que combine com as suas competências e envie uma mensagem ao responsável.
            </EstadoVazio>
          )}
          {solicitacoes.isSuccess && solicitacoes.data.length > 0 && (
            <ul className="folha lista-solicitacoes lista-solicitacoes-folha">
              {solicitacoes.data.map((solicitacao) => (
                <Item key={solicitacao.id} solicitacao={solicitacao} />
              ))}
            </ul>
          )}
        </section>
        <aside className="lateral" aria-label="Como funciona">
          <section className="bloco-lateral bloco-lateral-areia" aria-labelledby="titulo-como-funciona">
            <h2 id="titulo-como-funciona">Como funciona</h2>
            <ol className="passos">
              <li>Você pede para entrar em um projeto, com uma mensagem opcional.</li>
              <li>O responsável aceita ou recusa. Enquanto ele não responde, você pode desistir.</li>
              <li>Se for aceito, o contato da equipe aparece na página do projeto.</li>
            </ol>
          </section>
        </aside>
      </div>
    </div>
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
