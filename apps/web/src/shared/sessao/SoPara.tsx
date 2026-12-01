import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import type { TipoConta } from '../api/identidade'
import { useTitulo } from '../ui/titulo'
import { useConta } from './sessao'

/**
 * Tela só para um tipo de conta. Usada dentro da RotaProtegida, que já garantiu a sessão.
 * Para o outro tipo, a página simplesmente não existe; a API também recusa.
 */
export function SoPara({ tipo, children }: { tipo: TipoConta; children: ReactNode }) {
  const { data: conta } = useConta()
  if (!conta) return null
  if (conta.tipoConta !== tipo) return <Indisponivel />
  return children
}

function Indisponivel() {
  useTitulo('Página não encontrada')
  return (
    <section className="cartao">
      <h1>Página não encontrada</h1>
      <p>Esta página não está disponível para a sua conta.</p>
      <Link to="/projetos">Ver os projetos</Link>
    </section>
  )
}
