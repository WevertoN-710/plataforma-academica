import type { ReactNode } from 'react'

/**
 * Cabeçalho de página da versão final: sobretítulo opcional, o título da página (h1), uma
 * linha de contexto e a linha d'água por baixo (docs/design/direcao-visual.md).
 */
export function CabecalhoDePagina({
  idDoTitulo,
  titulo,
  sobretitulo,
  children,
}: {
  idDoTitulo: string
  titulo: string
  sobretitulo?: string
  /** A linha de contexto abaixo do título. */
  children?: ReactNode
}) {
  return (
    <div className="cabecalho-pagina">
      <div className="cabecalho-pagina-conteudo">
        {sobretitulo && <p className="sobretitulo">{sobretitulo}</p>}
        <h1 id={idDoTitulo}>{titulo}</h1>
        {children && <p className="cabecalho-pagina-subtitulo">{children}</p>}
      </div>
      <LinhaDagua />
    </div>
  )
}

/** O traço ondulado inspirado no rio Tocantins. Decorativo. */
export function LinhaDagua({ className = 'linha-dagua' }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 1440 56" preserveAspectRatio="none" aria-hidden="true" focusable="false">
      <path
        className="linha-dagua-areia"
        d="M0 34 C 140 18, 260 46, 410 32 S 690 12, 860 30 S 1150 50, 1300 32 S 1410 30, 1440 32"
        fill="none"
        strokeWidth="2"
        vectorEffect="non-scaling-stroke"
      />
      <path
        className="linha-dagua-verde"
        d="M0 44 C 180 30, 300 54, 470 42 S 760 24, 930 40 S 1210 56, 1350 42 S 1420 40, 1440 42"
        fill="none"
        strokeWidth="2"
        vectorEffect="non-scaling-stroke"
      />
    </svg>
  )
}
