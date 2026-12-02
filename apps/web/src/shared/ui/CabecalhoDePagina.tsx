import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { Icone } from './Icone'

/**
 * Cabeçalho de página da versão final: link de volta e sobretítulo opcionais, o título da
 * página (h1), uma linha de contexto, ações à direita no desktop e a linha d'água por baixo
 * (docs/design/direcao-visual.md).
 */
export function CabecalhoDePagina({
  idDoTitulo,
  titulo,
  sobretitulo,
  voltar,
  acoes,
  children,
}: {
  idDoTitulo?: string
  titulo: string
  sobretitulo?: ReactNode
  voltar?: { para: string; texto: string }
  /** Botões ou links da ação principal da página. */
  acoes?: ReactNode
  /** A linha de contexto abaixo do título. */
  children?: ReactNode
}) {
  return (
    <div className="cabecalho-pagina">
      <div className="cabecalho-pagina-conteudo">
        <div className="cabecalho-pagina-textos">
          {voltar && (
            <Link to={voltar.para} className="link-voltar">
              <Icone nome="voltar" />
              {voltar.texto}
            </Link>
          )}
          {sobretitulo && <p className="sobretitulo">{sobretitulo}</p>}
          <h1 id={idDoTitulo} className="quebra-longa">
            {titulo}
          </h1>
          {children && <p className="cabecalho-pagina-subtitulo">{children}</p>}
        </div>
        {acoes && <div className="cabecalho-pagina-acoes">{acoes}</div>}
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
        d="M0 34 C 140 18, 260 46, 410 32 S 690 12, 860 30 S 1150 50, 1300 32 C 1350 26, 1400 30, 1440 30"
        fill="none"
        strokeWidth="2"
        vectorEffect="non-scaling-stroke"
      />
      <path
        className="linha-dagua-verde"
        d="M0 44 C 180 30, 300 54, 470 42 S 760 24, 930 40 S 1210 56, 1350 42 C 1390 38, 1420 38, 1440 38"
        fill="none"
        strokeWidth="2"
        vectorEffect="non-scaling-stroke"
      />
    </svg>
  )
}
