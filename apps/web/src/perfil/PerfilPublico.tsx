import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { buscarPerfil, type Competencia, type Curso } from '../shared/api/perfil'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Esqueleto } from '../shared/ui/Estados'
import { Icone } from '../shared/ui/Icone'
import { PaginaNaoEncontrada } from '../shared/ui/PaginaNaoEncontrada'
import { useTitulo } from '../shared/ui/titulo'

/** Perfil de outra pessoa, só leitura. Nunca mostra matrícula nem e-mail: a API não os envia. */
export function PerfilPublico() {
  const { id = '' } = useParams()
  const perfil = useQuery({ queryKey: ['perfil', id], queryFn: () => buscarPerfil(id) })
  useTitulo(perfil.data ? perfil.data.nomeExibicao : 'Perfil')

  if (perfil.isSuccess && perfil.data === null) {
    return <PaginaNaoEncontrada titulo="Perfil não encontrado" mensagem="O perfil não existe ou não está disponível." />
  }
  if (!perfil.data) {
    return (
      <div className="pagina">
        <CabecalhoDePagina titulo="Perfil" sobretitulo="Perfil" />
        <div className="pagina-corpo">
          {perfil.isPending && <Esqueleto rotulo="Carregando o perfil…" quantidade={1} />}
          {perfil.isError && <Aviso tipo="erro">{perfil.error.message}</Aviso>}
        </div>
      </div>
    )
  }
  const { nomeExibicao, curso, apresentacao, competencias } = perfil.data
  return (
    <div className="pagina">
      <CabecalhoDePagina titulo={nomeExibicao} sobretitulo="Perfil">
        {curso?.nomeExibicao}
      </CabecalhoDePagina>
      <div className="pagina-corpo">
        <div className="folha folha-leitura">
          <h2>Apresentação</h2>
          {apresentacao ? (
            <p className="texto-livre">{apresentacao}</p>
          ) : (
            <p className="campo-dica">Esta pessoa ainda não escreveu uma apresentação.</p>
          )}
          <h2>Competências</h2>
          <ListaDeCompetencias competencias={competencias} />
          <Link to="/" className="link-voltar">
            <Icone nome="voltar" />
            Ir para o início
          </Link>
        </div>
      </div>
    </div>
  )
}

export function NomeDoCurso({ curso }: { curso: Curso | null }) {
  if (!curso) return null
  return <p className="perfil-curso">{curso.nomeExibicao}</p>
}

export function ListaDeCompetencias({ competencias }: { competencias: Competencia[] }) {
  if (competencias.length === 0) {
    return <p className="campo-dica">Nenhuma competência escolhida.</p>
  }
  return (
    <ul className="etiquetas" aria-label="Competências">
      {competencias.map((competencia) => (
        <li key={competencia.id} className="etiqueta">
          {competencia.nome}
        </li>
      ))}
    </ul>
  )
}
