import { useQuery } from '@tanstack/react-query'
import type { CSSProperties, ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useMeuPerfil } from '../perfil/consultas'
import { buscarFeed, formatarData, type Sugestao } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Icone } from '../shared/ui/Icone'
import { CompetenciasDoProjeto } from './componentes'
import { textoDasVagas } from './formatos'

/**
 * Início do aluno, "Sugestões para você" (RF-NUC-11): cabeçalho de página e, no corpo, a
 * lista de sugestões com a coluna lateral que a área logada passa em `lateral`.
 */
export function Sugestoes({ lateral }: { lateral?: ReactNode }) {
  const feed = useQuery({ queryKey: ['feed'], queryFn: buscarFeed })
  const perfil = useMeuPerfil()
  const primeiroNome = perfil.data?.nomeExibicao?.trim().split(/\s+/)[0]

  return (
    <div className="pagina">
      <CabecalhoDePagina idDoTitulo="titulo-sugestoes" titulo="Sugestões para você" sobretitulo="Início">
        <Saudacao primeiroNome={primeiroNome} feed={feed.data} />
      </CabecalhoDePagina>
      <div className={lateral ? 'pagina-corpo pagina-corpo-duas-colunas' : 'pagina-corpo'}>
        <section aria-labelledby="titulo-sugestoes">
          {feed.isPending && <Esqueleto />}
          {feed.isError && <Aviso tipo="erro">{feed.error.message}</Aviso>}
          {feed.isSuccess && feed.data.semCompetencias && (
            <div className="convite-competencias">
              <Aviso tipo="info">
                Adicione suas competências ao perfil para ver os projetos mais compatíveis com você.
              </Aviso>
              <Link to="/perfil" className="botao botao-principal">
                Completar perfil
              </Link>
              {feed.data.itens.length > 0 && <p className="projeto-meta">Enquanto isso, os projetos mais recentes:</p>}
            </div>
          )}
          {feed.isSuccess && feed.data.itens.length === 0 && (
            <p role="status">
              {feed.data.semCompetencias
                ? 'Nenhum projeto aberto no momento.'
                : 'Nenhum projeto aberto com competências em comum com o seu perfil.'}{' '}
              <Link to="/projetos">Ver todos os projetos</Link>
            </p>
          )}
          {feed.isSuccess && feed.data.itens.length > 0 && (
            <ul className="lista-sugestoes">
              {feed.data.itens.map((sugestao) => (
                <CartaoDeSugestao key={sugestao.id} sugestao={sugestao} comPercentual={!feed.data.semCompetencias} />
              ))}
            </ul>
          )}
        </section>
        {lateral}
      </div>
    </div>
  )
}

function Saudacao({
  primeiroNome,
  feed,
}: {
  primeiroNome?: string
  feed?: { semCompetencias: boolean; itens: Sugestao[] }
}) {
  const ola = primeiroNome ? `Olá, ${primeiroNome}. ` : ''
  if (!feed || feed.semCompetencias || feed.itens.length === 0) {
    return <>{ola}Aqui aparecem os projetos abertos que combinam com as suas competências.</>
  }
  const total = feed.itens.length
  return (
    <>
      {ola}
      <strong>{total === 1 ? '1 projeto aberto combina' : `${total} projetos abertos combinam`}</strong> com as suas
      competências, do mais ao menos compatível.
    </>
  )
}

/** Três cartões vazios enquanto o feed carrega; o texto fica para leitores de tela. */
function Esqueleto() {
  return (
    <>
      <p role="status" className="so-leitor">
        Carregando as sugestões…
      </p>
      <ul className="lista-sugestoes" aria-hidden="true">
        <li className="sugestao sugestao-esqueleto" />
        <li className="sugestao sugestao-esqueleto" />
        <li className="sugestao sugestao-esqueleto" />
      </ul>
    </>
  )
}

function CartaoDeSugestao({ sugestao, comPercentual }: { sugestao: Sugestao; comPercentual: boolean }) {
  const titulo = `titulo-sugestao-${sugestao.id}`
  return (
    <li className={comPercentual ? 'sugestao' : 'sugestao sugestao-sem-percentual'} aria-labelledby={titulo}>
      {comPercentual && (
        <div className="anel-bloco">
          <p className="so-leitor">{`${sugestao.percentual}% compatível`}</p>
          <span className="anel" style={{ '--percentual': sugestao.percentual } as CSSProperties} aria-hidden="true">
            <span className="anel-numero">{sugestao.percentual}%</span>
          </span>
          <span className="anel-rotulo" aria-hidden="true">
            compatível
          </span>
        </div>
      )}
      <div>
        <h2 id={titulo} className="quebra-longa">
          <Link to={`/projetos/${sugestao.id}`}>{sugestao.titulo}</Link>
        </h2>
        <ul className="meta-icones">
          <li>
            <Icone nome="vagas" />
            {textoDasVagas(sugestao.vagasRestantes, sugestao.vagas)}
          </li>
          {sugestao.inscricoesAte && (
            <li>
              <Icone nome="prazo" />
              Inscrições até {formatarData(sugestao.inscricoesAte)}
            </li>
          )}
        </ul>
        {comPercentual ? (
          <CompetenciasDoProjeto
            competencias={sugestao.competenciasEmComum}
            emComum={sugestao.competenciasEmComum}
            rotulo="Competências em comum"
          />
        ) : (
          <CompetenciasDoProjeto competencias={sugestao.competencias} maximo={4} />
        )}
      </div>
    </li>
  )
}
