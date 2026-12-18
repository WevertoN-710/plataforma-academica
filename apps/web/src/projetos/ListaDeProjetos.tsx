import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { formatarData, listarAreas, listarProjetos, NOMES_DAS_MODALIDADES } from '../shared/api/projetos'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Campo } from '../shared/ui/Campo'
import { Esqueleto, EstadoVazio } from '../shared/ui/Estados'
import { Icone } from '../shared/ui/Icone'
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

  const filtrado = Boolean(filtro.busca || filtro.area)

  return (
    <div className="pagina">
      <CabecalhoDePagina titulo="Projetos" sobretitulo="Pesquisa e extensão">
        Os projetos abertos no campus, dos mais recentes aos mais antigos.
      </CabecalhoDePagina>
      <div className="pagina-corpo pagina-corpo-filtros">
        <form className="bloco-lateral busca-de-projetos" role="search" onSubmit={aoBuscar}>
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
            <Icone nome="busca" />
            Buscar
          </button>
        </form>

        <section aria-label="Resultados">
          {projetos.isPending && <Esqueleto rotulo="Carregando os projetos…" />}
          {projetos.isError && <Aviso tipo="erro">{projetos.error.message}</Aviso>}
          {projetos.isSuccess && projetos.data.itens.length === 0 && (
            <EstadoVazio titulo={filtrado ? 'Nenhum projeto encontrado.' : 'Nenhum projeto aberto.'}>
              {filtrado
                ? 'Tente outras palavras ou escolha todas as áreas.'
                : 'Quando um servidor publicar um projeto, ele aparece aqui.'}
            </EstadoVazio>
          )}
          {projetos.isSuccess && projetos.data.itens.length > 0 && (
            <ul className="lista-itens">
              {projetos.data.itens.map((projeto) => (
                <li key={projeto.id} className="item-projeto item-sem-percentual">
                  <div>
                    <p className="sobretitulo">
                      {NOMES_DAS_MODALIDADES[projeto.modalidade]} · {projeto.area}
                    </p>
                    <h2 className="quebra-longa">
                      <Link to={`/projetos/${projeto.id}`}>{projeto.titulo}</Link>
                    </h2>
                    <ul className="meta-icones">
                      <li>
                        <Icone nome="vagas" />
                        {textoDasVagas(projeto.vagasRestantes, projeto.vagas)}
                      </li>
                      {projeto.aceitaSolicitacoes ? (
                        projeto.inscricoesAte && (
                          <li>
                            <Icone nome="prazo" />
                            Inscrições até {formatarData(projeto.inscricoesAte)}
                          </li>
                        )
                      ) : (
                        <li>
                          <Icone nome="prazo" />
                          Inscrições encerradas
                        </li>
                      )}
                    </ul>
                    <CompetenciasDoProjeto competencias={projeto.competencias} maximo={4} />
                  </div>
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
      </div>
    </div>
  )
}
