import { useQuery } from '@tanstack/react-query'
import { buscarConta } from '../api/identidade'

export const CHAVE_DA_CONTA = ['conta'] as const

/** Conta da sessão; `null` quando não há sessão. */
export function useConta() {
  return useQuery({ queryKey: CHAVE_DA_CONTA, queryFn: buscarConta, staleTime: 60_000 })
}

/**
 * A conta já lida por outra parte da página, sem pedir à API: o cabeçalho usa isto para
 * não consultar a sessão nas páginas públicas (cadastro, ativação, recuperação).
 */
export function useContaJaCarregada() {
  return useQuery({ queryKey: CHAVE_DA_CONTA, queryFn: buscarConta, enabled: false })
}
