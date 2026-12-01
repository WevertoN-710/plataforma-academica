import { useEffect, useLayoutEffect, useState } from 'react'

// Os links dos e-mails trazem o token no fragmento (#token=...), que o navegador não envia
// ao servidor. A tela lê o token e o tira da barra de endereço antes do primeiro desenho,
// para que ele não fique à vista, no histórico nem em um print.

/** Lê o token do fragmento da URL atual, sem alterá-la. */
export function lerTokenDoFragmento(): string | null {
  const token = new URLSearchParams(window.location.hash.slice(1)).get('token')
  return token?.trim() ? token.trim() : null
}

/** Remove o fragmento da URL atual, sem recarregar nem criar entrada no histórico. */
export function removerFragmentoDaUrl(): void {
  if (!window.location.hash) return
  const { pathname, search } = window.location
  window.history.replaceState(window.history.state, '', pathname + search)
}

/**
 * Token lido do fragmento, e a função para descartá-lo (por exemplo, depois de o servidor
 * recusar o link). A leitura inicial fica no inicializador, que não altera nada; a remoção
 * vem logo depois, antes que a tela apareça.
 *
 * Um link aberto na mesma aba em que a tela já está muda só o fragmento: o navegador não
 * recarrega a página e a tela não é montada de novo. Por isso o fragmento também é lido a
 * cada `hashchange`.
 */
export function useTokenDoFragmento(): [string | null, () => void] {
  const [token, setToken] = useState(lerTokenDoFragmento)
  useLayoutEffect(removerFragmentoDaUrl, [])
  useEffect(() => {
    function aoMudarFragmento() {
      const novo = lerTokenDoFragmento()
      removerFragmentoDaUrl()
      if (novo) setToken(novo)
    }
    window.addEventListener('hashchange', aoMudarFragmento)
    return () => window.removeEventListener('hashchange', aoMudarFragmento)
  }, [])
  return [token, () => setToken(null)]
}
