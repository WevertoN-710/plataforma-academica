import type { ReactNode } from 'react'

/**
 * Estado vazio: um trecho curto da linha d'água, o que aconteceu e a próxima ação. O texto
 * principal é anunciado (role="status"), como os avisos de lista vazia de antes.
 */
export function EstadoVazio({ titulo, children, acao }: { titulo: string; children?: ReactNode; acao?: ReactNode }) {
  return (
    <div className="estado-vazio">
      <svg className="estado-vazio-onda" viewBox="0 0 120 28" aria-hidden="true" focusable="false">
        <path className="linha-dagua-areia" d="M2 12 C 22 2, 38 22, 60 12 S 98 2, 118 12" fill="none" strokeWidth="2" />
        <path className="linha-dagua-verde" d="M2 20 C 24 10, 40 30, 62 20 S 100 10, 118 20" fill="none" strokeWidth="2" />
      </svg>
      <p className="estado-vazio-titulo" role="status">
        {titulo}
      </p>
      {children && <p className="estado-vazio-texto">{children}</p>}
      {acao}
    </div>
  )
}

/** Blocos vazios na forma do conteúdo enquanto ele carrega; o texto fica para leitores de tela. */
export function Esqueleto({ rotulo, quantidade = 3 }: { rotulo: string; quantidade?: number }) {
  return (
    <>
      <p role="status" className="so-leitor">
        {rotulo}
      </p>
      <div className="lista-itens" aria-hidden="true">
        {Array.from({ length: quantidade }, (_, indice) => (
          <div key={indice} className="esqueleto bloco-esqueleto" />
        ))}
      </div>
    </>
  )
}
