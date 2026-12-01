import { useQuery } from '@tanstack/react-query'
import { buscarConta } from '../api/identidade'

export const CHAVE_DA_CONTA = ['conta'] as const

/** Conta da sessão; `null` quando não há sessão. */
export function useConta() {
  return useQuery({ queryKey: CHAVE_DA_CONTA, queryFn: buscarConta, staleTime: 60_000 })
}
