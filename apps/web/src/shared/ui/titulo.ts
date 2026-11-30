import { useEffect } from 'react'

/** Título da aba do navegador, lido também por leitores de tela ao trocar de página. */
export function useTitulo(titulo: string) {
  useEffect(() => {
    document.title = `${titulo} · Rede Acadêmica Colaborativa`
  }, [titulo])
}
