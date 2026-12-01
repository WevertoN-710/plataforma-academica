import { useId, type InputHTMLAttributes, type ReactNode } from 'react'

export type PropsDoCampo = Omit<InputHTMLAttributes<HTMLInputElement>, 'id' | 'onChange' | 'value'> & {
  rotulo: string
  valor: string
  aoMudar: (valor: string) => void
  /** Orientação permanente, mostrada abaixo do campo. */
  dica?: ReactNode
  /** Erro deste campo; ligado ao campo e anunciado. */
  erro?: string | null
}

export function Campo({ rotulo, valor, aoMudar, dica, erro, ...atributos }: PropsDoCampo) {
  const id = useId()
  const idDaDica = `${id}-dica`
  const idDoErro = `${id}-erro`
  const descricao = [dica ? idDaDica : null, erro ? idDoErro : null].filter(Boolean).join(' ')
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      <input
        id={id}
        value={valor}
        onChange={(evento) => aoMudar(evento.target.value)}
        aria-invalid={erro ? true : undefined}
        aria-describedby={descricao || undefined}
        {...atributos}
      />
      {dica && (
        <div id={idDaDica} className="campo-dica">
          {dica}
        </div>
      )}
      <p id={idDoErro} className="campo-erro" aria-live="polite">
        {erro}
      </p>
    </div>
  )
}
