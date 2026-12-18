import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { buscarPerfil, type Competencia, type Curso } from '../shared/api/perfil'
import { Aviso } from '../shared/ui/Aviso'
import { useTitulo } from '../shared/ui/titulo'

/** Perfil de outra pessoa, só leitura. Nunca mostra matrícula nem e-mail: a API não os envia. */
export function PerfilPublico() {
  const { id = '' } = useParams()
  const perfil = useQuery({ queryKey: ['perfil', id], queryFn: () => buscarPerfil(id) })
  useTitulo(perfil.data ? perfil.data.nomeExibicao : 'Perfil')

  return (
    <section className="cartao cartao-largo">
      {perfil.isPending && <p role="status">Carregando…</p>}
      {perfil.isError && <Aviso tipo="erro">{perfil.error.message}</Aviso>}
      {perfil.isSuccess && perfil.data === null && (
        <>
          <h1>Perfil não encontrado</h1>
          <p>O perfil não existe ou não está disponível.</p>
        </>
      )}
      {perfil.data && (
        <>
          <h1 className="quebra-longa">{perfil.data.nomeExibicao}</h1>
          <NomeDoCurso curso={perfil.data.curso} />
          {perfil.data.apresentacao && <p className="texto-livre">{perfil.data.apresentacao}</p>}
          <h2>Competências</h2>
          <ListaDeCompetencias competencias={perfil.data.competencias} />
        </>
      )}
      <Link to="/">Ir para o início</Link>
    </section>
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
