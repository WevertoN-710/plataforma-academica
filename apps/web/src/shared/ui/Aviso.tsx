import type { ReactNode } from 'react'

// Erro é anunciado na hora (role="alert"); sucesso e informação, sem interromper.
export function Aviso({ tipo, children }: { tipo: 'erro' | 'sucesso' | 'info'; children: ReactNode }) {
  return (
    <div className={`aviso aviso-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      {children}
    </div>
  )
}
