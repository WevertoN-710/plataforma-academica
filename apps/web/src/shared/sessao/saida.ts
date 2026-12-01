import { useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ehErroDaApi } from '../api/cliente'

/**
 * Sair (ou encerrar todas as sessões): chama a API, limpa o cache e recarrega a página,
 * para que nada da conta fique na memória.
 */
export function useSaida() {
  const queryClient = useQueryClient()
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  async function encerrar(acao: () => Promise<void>) {
    setErro(null)
    setEnviando(true)
    try {
      await acao()
    } catch (falha) {
      // 401: a sessão já tinha acabado, e o resultado é o mesmo de sair.
      if (!ehErroDaApi(falha, 401)) {
        setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível sair.')
        setEnviando(false)
        return
      }
    }
    queryClient.clear()
    window.location.reload()
  }

  return { encerrar, enviando, erro }
}
