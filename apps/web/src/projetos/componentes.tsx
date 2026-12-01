import type { Competencia } from '../shared/api/perfil'
import { NOMES_DAS_SITUACOES, type StatusSolicitacao } from '../shared/api/projetos'

/**
 * Competências exigidas por um projeto. As que a pessoa também tem aparecem destacadas,
 * com o destaque dito também em texto para leitores de tela.
 */
export function CompetenciasDoProjeto({
  competencias,
  emComum = [],
  maximo,
  rotulo = 'Competências exigidas',
}: {
  competencias: Competencia[]
  emComum?: Competencia[]
  /** Mostra só as primeiras e um "+N" para o resto. */
  maximo?: number
  rotulo?: string
}) {
  const comuns = new Set(emComum.map((competencia) => competencia.id))
  const visiveis = maximo === undefined ? competencias : competencias.slice(0, maximo)
  const restantes = competencias.length - visiveis.length
  return (
    <ul className="etiquetas" aria-label={rotulo}>
      {visiveis.map((competencia) => {
        const comum = comuns.has(competencia.id)
        return (
          <li key={competencia.id} className={comum ? 'etiqueta etiqueta-em-comum' : 'etiqueta'}>
            {comum && <span aria-hidden="true">✓ </span>}
            {competencia.nome}
            {comum && <span className="so-leitor"> (você tem)</span>}
          </li>
        )
      })}
      {restantes > 0 && (
        <li className="etiqueta etiqueta-mais">
          +{restantes}
          <span className="so-leitor"> competências</span>
        </li>
      )}
    </ul>
  )
}

export function Situacao({ status }: { status: StatusSolicitacao }) {
  return <span className={`situacao situacao-${status.toLowerCase()}`}>{NOMES_DAS_SITUACOES[status]}</span>
}

/**
 * Situação do projeto, quando ele não aceita mais solicitações: inscrições encerradas ou
 * vagas esgotadas. Projeto aberto e com vagas não mostra etiqueta.
 */
export function SituacaoDoProjeto({ encerrado, vagasRestantes }: { encerrado: boolean; vagasRestantes: number }) {
  if (encerrado) return <span className="situacao situacao-encerrado">Encerrado</span>
  if (vagasRestantes <= 0) return <span className="situacao situacao-sem-vagas">Sem vagas</span>
  return null
}
