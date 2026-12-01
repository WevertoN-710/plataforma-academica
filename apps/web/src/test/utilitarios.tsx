import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { StrictMode } from 'react'
import { BrowserRouter } from 'react-router-dom'
import { vi } from 'vitest'
import { Rotas } from '../App'

export type Chamada = {
  url: string
  metodo: string
  cabecalhos: Record<string, string>
  corpo: unknown
}
type Responder = (chamada: Chamada) => Response

export function resposta(status: number, corpo?: unknown, cabecalhos: Record<string, string> = {}) {
  if (corpo === undefined) {
    return new Response(null, { status, headers: cabecalhos })
  }
  return new Response(JSON.stringify(corpo), {
    status,
    headers: { 'Content-Type': 'application/json', ...cabecalhos },
  })
}

/**
 * Substitui o fetch por respostas por "MÉTODO caminho". Rota não prevista responde 404.
 * Devolve as chamadas feitas, na ordem.
 */
export function simularApi(rotas: Record<string, Responder>) {
  const chamadas: Chamada[] = []
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init: RequestInit = {}) => {
      const chamada: Chamada = {
        url,
        metodo: init.method ?? 'GET',
        cabecalhos: { ...(init.headers as Record<string, string>) },
        corpo: typeof init.body === 'string' ? JSON.parse(init.body) : undefined,
      }
      chamadas.push(chamada)
      const responder = rotas[`${chamada.metodo} ${url}`]
      return responder ? responder(chamada) : resposta(404)
    }),
  )
  return chamadas
}

/** Monta a aplicação inteira no endereço indicado, com cache novo. */
/** @param opcoes.strictMode envolve a aplicação no `StrictMode`, como em `main.tsx` */
export function renderizarEm(endereco: string, opcoes: { strictMode?: boolean } = {}) {
  window.history.replaceState(null, '', endereco)
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const aplicacao = (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Rotas />
      </BrowserRouter>
    </QueryClientProvider>
  )
  return render(opcoes.strictMode ? <StrictMode>{aplicacao}</StrictMode> : aplicacao)
}
