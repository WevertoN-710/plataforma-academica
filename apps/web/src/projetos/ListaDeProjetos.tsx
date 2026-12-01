import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { formatarData, listarAreas, listarProjetos, NOMES_DAS_MODALIDADES } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { Campo } from '../shared/ui/Campo'
import { Selecao } from '../shared/ui/Selecao'
import { useTitulo } from '../shared/ui/titulo'
import { CompetenciasDoProjeto } from './componentes'
import { textoDasVagas } from './formatos'

/** Projetos abertos, mais recentes primeiro, com busca por texto e filtro por área. */
export function ListaDeProjetos() {
  useTitulo('Projetos')
  const [termo, setTermo] = useState('')
  const [area, setArea] = useState('')
  // A busca só vai à API ao enviar o formulário.
  const [filtro, setFiltro] = useState({ busca: '', area: '' })
  const [pagina, setPagina] = useState(0)

  const areas = useQuery({ queryKey: ['areas'], queryFn: listarAreas, staleTime: Infinity })
  const projetos = useQuery({
    queryKey: ['projetos', filtro.busca, filtro.area, pagina],
    queryFn: () => listarProjetos(filtro.busca, filtro.area, pagina),
  })

  function aoBuscar(evento: FormEvent) {
    evento.preventDefault()
    setPagina(0)
    setFiltro({ busca: termo.trim(), area })
  }

  return (
    <section className="cartao cartao-largo">
      <h1>Projetos</h1>
      <form className="busca-de-projetos" role="search" onSubmit={aoBuscar}>
        <Campo rotulo="Buscar" type="search" valor={termo} aoMudar={setTermo} placeholder="Título ou descrição" />
        <Selecao rotulo="Área" valor={area} aoMudar={setArea}>
          <option value="">Todas as áreas</option>
          {areas.data?.map((nome) => (
            <option key={nome} value={nome}>
              {nome}
            </option>
          ))}
        </Selecao>
        <button type="submit" className="botao botao-principal">
          Buscar
        </button>
      </form>

      {projetos.isPending && <p role="status">Carregando…</p>}
      {projetos.isError && <Aviso tipo="erro">{projetos.error.message}</Aviso>}
      {projetos.isSuccess && projetos.data.itens.length === 0 && (
        <p role="status">{filtro.busca || filtro.area ? 'Nenhum projeto encontrado.' : 'Nenhum projeto aberto.'}</p>
      )}
      {projetos.isSuccess && projetos.data.itens.length > 0 && (
        <ul className="lista-projetos">
          {projetos.data.itens.map((projeto) => (
            <li key={projeto.id} className="cartao-projeto">
              <h2 className="quebra-longa">
                <Link to={`/projetos/${projeto.id}`}>{projeto.titulo}</Link>
              </h2>
              <p className="projeto-meta">
                {NOMES_DAS_MODALIDADES[projeto.modalidade]} · {projeto.area}
              </p>
              <p className="projeto-meta">
                {textoDasVagas(projeto.vagasRestantes, projeto.vagas)}
                {projeto.aceitaSolicitacoes
                  ? projeto.inscricoesAte && ` · Inscrições até ${formatarData(projeto.inscricoesAte)}`
                  : ' · Inscrições encerradas'}
              </p>
              <CompetenciasDoProjeto competencias={projeto.competencias} maximo={4} />
            </li>
          ))}
        </ul>
      )}
      {projetos.isSuccess && projetos.data.totalDePaginas > 1 && (
        <nav className="paginacao" aria-label="Páginas">
          <button
            type="button"
            className="botao botao-secundario"
            disabled={pagina === 0}
            onClick={() => setPagina(pagina - 1)}
          >
            Página anterior
          </button>
          <span>
            Página {pagina + 1} de {projetos.data.totalDePaginas}
          </span>
          <button
            type="button"
            className="botao botao-secundario"
            disabled={pagina + 1 >= projetos.data.totalDePaginas}
            onClick={() => setPagina(pagina + 1)}
          >
            Próxima página
          </button>
        </nav>
      )}
    </section>
  )
}
