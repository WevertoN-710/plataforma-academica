import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { buscarFeed, formatarData, type Sugestao } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { CompetenciasDoProjeto } from './componentes'
import { textoDasVagas } from './formatos'

/** Bloco "Sugestões para você" da área logada do aluno (RF-NUC-11). */
export function Sugestoes() {
  const feed = useQuery({ queryKey: ['feed'], queryFn: buscarFeed })

  return (
    <section className="cartao cartao-largo" aria-labelledby="titulo-sugestoes">
      <h1 id="titulo-sugestoes">Sugestões para você</h1>
      {feed.isSuccess && !feed.data.semCompetencias && feed.data.itens.length > 0 && (
        <p className="sugestoes-explicacao">
          Projetos abertos, do mais ao menos compatível: o percentual compara as suas competências com as
          exigidas por cada projeto.
        </p>
      )}
      {feed.isPending && <p role="status">Carregando as sugestões…</p>}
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
  )
}

function CartaoDeSugestao({ sugestao, comPercentual }: { sugestao: Sugestao; comPercentual: boolean }) {
  const titulo = `titulo-sugestao-${sugestao.id}`
  return (
    <li className="cartao-sugestao" aria-labelledby={titulo}>
      {comPercentual && (
        <div className="compatibilidade-bloco">
          <p className="compatibilidade">{`${sugestao.percentual}% compatível`}</p>
          <span className="medidor" aria-hidden="true">
            <span className="medidor-preenchido" style={{ width: `${sugestao.percentual}%` }} />
          </span>
        </div>
      )}
      <h2 id={titulo} className="quebra-longa">
        <Link to={`/projetos/${sugestao.id}`}>{sugestao.titulo}</Link>
      </h2>
      <p className="projeto-meta">
        {textoDasVagas(sugestao.vagasRestantes, sugestao.vagas)}
        {sugestao.inscricoesAte && ` · Inscrições até ${formatarData(sugestao.inscricoesAte)}`}
      </p>
      {comPercentual && (
        <p className="rotulo-etiquetas" aria-hidden="true">
          Em comum com você
        </p>
      )}
      {comPercentual && (
        <CompetenciasDoProjeto
          competencias={sugestao.competenciasEmComum}
          emComum={sugestao.competenciasEmComum}
          rotulo="Competências em comum"
        />
      )}
      {!comPercentual && <CompetenciasDoProjeto competencias={sugestao.competencias} maximo={4} />}
    </li>
  )
}
