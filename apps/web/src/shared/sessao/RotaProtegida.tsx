import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { Aviso } from '../ui/Aviso'
import { useConta } from './sessao'

export function RotaProtegida({ children }: { children: ReactNode }) {
  const conta = useConta()
  if (conta.isPending) {
    return <p role="status">Carregando…</p>
  }
  if (conta.isError) {
    return <Aviso tipo="erro">{conta.error.message}</Aviso>
  }
  if (conta.data === null) {
    return <Navigate to="/entrar" replace />
  }
  return children
}
