import { useQuery } from '@tanstack/react-query'
import { useEffect, useId, useState, type KeyboardEvent } from 'react'
import { buscarCompetencias, MAXIMO_DE_COMPETENCIAS, type Competencia } from '../shared/api/perfil'

const ESPERA_DA_BUSCA_MS = 250

type Props = {
  selecionadas: Competencia[]
  aoMudar: (competencias: Competencia[]) => void
  /** Quantas podem ser escolhidas: 15 no perfil, 10 num projeto. */
  limite?: number
  rotulo?: string
}

/**
 * Escolha de competências da taxonomia: busca com sugestões (combobox acessível),
 * etiquetas removíveis e o contador "x de 15". O limite impede escolher além dele.
 */
export function SeletorDeCompetencias({
  selecionadas,
  aoMudar,
  limite = MAXIMO_DE_COMPETENCIAS,
  rotulo = 'Competências',
}: Props) {
  const id = useId()
  const idDaLista = `${id}-sugestoes`
  const idDoContador = `${id}-contador`
  const idDoErro = `${id}-erro`
  const [termo, setTermo] = useState('')
  const [termoBuscado, setTermoBuscado] = useState('')
  const [ativa, setAtiva] = useState(-1)
  const [aberta, setAberta] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  // Busca só depois de uma pausa na digitação, para não pedir a cada tecla.
  useEffect(() => {
    const espera = setTimeout(() => setTermoBuscado(termo.trim()), ESPERA_DA_BUSCA_MS)
    return () => clearTimeout(espera)
  }, [termo])

  const busca = useQuery({
    queryKey: ['competencias', termoBuscado],
    queryFn: () => buscarCompetencias(termoBuscado),
    enabled: termoBuscado.length > 0,
    staleTime: Infinity,
  })

  const jaEscolhidas = new Set(selecionadas.map((competencia) => competencia.id))
  const grupos = (termoBuscado ? (busca.data ?? []) : [])
    .map((grupo) => ({
      area: grupo.area,
      itens: grupo.competencias
        .filter((item) => !jaEscolhidas.has(item.id))
        .map((item) => ({ ...item, area: grupo.area })),
    }))
    .filter((grupo) => grupo.itens.length > 0)
  const sugestoes = grupos.flatMap((grupo) => grupo.itens)
  const mostrarLista = aberta && termo.trim().length > 0 && termoBuscado.length > 0
  const noLimite = selecionadas.length >= limite

  function escolher(competencia: Competencia) {
    if (noLimite) {
      setErro(`Você já escolheu ${limite} competências. Remova uma para escolher outra.`)
      return
    }
    setErro(null)
    aoMudar([...selecionadas, competencia])
    setTermo('')
    setTermoBuscado('')
    setAtiva(-1)
  }

  function remover(competencia: Competencia) {
    setErro(null)
    aoMudar(selecionadas.filter((item) => item.id !== competencia.id))
  }

  function aoTeclar(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.key === 'ArrowDown' && sugestoes.length > 0) {
      evento.preventDefault()
      setAberta(true)
      setAtiva((atual) => (atual + 1) % sugestoes.length)
    } else if (evento.key === 'ArrowUp' && sugestoes.length > 0) {
      evento.preventDefault()
      setAtiva((atual) => (atual <= 0 ? sugestoes.length - 1 : atual - 1))
    } else if (evento.key === 'Enter' && mostrarLista && ativa >= 0 && ativa < sugestoes.length) {
      // Sem isto, o Enter enviaria o formulário do perfil.
      evento.preventDefault()
      escolher(sugestoes[ativa])
    } else if (evento.key === 'Escape') {
      setAberta(false)
      setAtiva(-1)
    }
  }

  const idDaOpcao = (indice: number) => `${id}-opcao-${indice}`
  const indiceDe = new Map(sugestoes.map((sugestao, indice) => [sugestao.id, indice]))

  return (
    <div className="campo seletor">
      <div className="seletor-cabecalho">
        <label htmlFor={`${id}-busca`}>{rotulo}</label>
        <p
          id={idDoContador}
          className={noLimite ? 'contador-competencias contador-no-limite' : 'contador-competencias'}
          aria-live="polite"
        >
          <span className="medidor medidor-contador" aria-hidden="true">
            <span
              className="medidor-preenchido"
              style={{ width: `${Math.min(100, (selecionadas.length / limite) * 100)}%` }}
            />
          </span>
          {selecionadas.length} de {limite}
        </p>
      </div>

      {selecionadas.length > 0 && (
        <ul className="etiquetas" aria-label={`${rotulo} escolhidas`}>
          {selecionadas.map((competencia) => (
            <li key={competencia.id} className="etiqueta">
              <span>{competencia.nome}</span>
              <button
                type="button"
                className="etiqueta-remover"
                aria-label={`Remover ${competencia.nome}`}
                onClick={() => remover(competencia)}
              >
                ×
              </button>
            </li>
          ))}
        </ul>
      )}

      <div className="seletor-busca">
        <input
          id={`${id}-busca`}
          type="text"
          role="combobox"
          autoComplete="off"
          placeholder="Busque por nome, como Java ou Estatística"
          aria-autocomplete="list"
          aria-expanded={mostrarLista}
          aria-controls={idDaLista}
          aria-activedescendant={mostrarLista && ativa >= 0 ? idDaOpcao(ativa) : undefined}
          aria-describedby={`${idDoContador} ${idDoErro}`}
          aria-invalid={erro ? true : undefined}
          value={termo}
          onChange={(evento) => {
            setTermo(evento.target.value)
            setAberta(true)
            setAtiva(-1)
          }}
          onKeyDown={aoTeclar}
          onFocus={() => setAberta(true)}
          onBlur={() => setAberta(false)}
        />
        <ul id={idDaLista} role="listbox" aria-label="Sugestões" className="sugestoes" hidden={!mostrarLista}>
          {mostrarLista && busca.isPending && (
            <li role="presentation" className="sugestoes-aviso">
              Buscando…
            </li>
          )}
          {mostrarLista && busca.isError && (
            <li role="presentation" className="sugestoes-aviso">
              Não foi possível buscar. Tente de novo.
            </li>
          )}
          {mostrarLista && busca.isSuccess && sugestoes.length === 0 && (
            <li role="presentation" className="sugestoes-aviso">
              Nenhuma competência encontrada.
            </li>
          )}
          {mostrarLista &&
            grupos.map((grupo) => (
              <li key={grupo.area} role="presentation">
                <ul role="group" aria-label={grupo.area}>
                  <li role="presentation" className="sugestoes-area" aria-hidden="true">
                    {grupo.area}
                  </li>
                  {grupo.itens.map((item) => {
                    const meu = indiceDe.get(item.id) ?? -1
                    return (
                      <li
                        key={item.id}
                        id={idDaOpcao(meu)}
                        role="option"
                        aria-selected={meu === ativa}
                        aria-disabled={noLimite || undefined}
                        className={meu === ativa ? 'sugestao sugestao-ativa' : 'sugestao'}
                        // mousedown, e não click: o click viria depois do blur, com a lista já fechada.
                        onMouseDown={(evento) => {
                          evento.preventDefault()
                          escolher(item)
                        }}
                      >
                        {item.nome}
                      </li>
                    )
                  })}
                </ul>
              </li>
            ))}
        </ul>
      </div>
      <p id={idDoErro} className="campo-erro" role="alert">
        {erro}
      </p>
    </div>
  )
}
