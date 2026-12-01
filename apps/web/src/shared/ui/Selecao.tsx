import { useId, type ReactNode } from 'react'

type Props = {
  rotulo: string
  valor: string
  aoMudar: (valor: string) => void
  /** As opções, como elementos `<option>` ou `<optgroup>`. */
  children: ReactNode
  erro?: string | null
  required?: boolean
  disabled?: boolean
}

/** Como o `Campo`, para uma lista de seleção. */
export function Selecao({ rotulo, valor, aoMudar, children, erro, required, disabled }: Props) {
  const id = useId()
  const idDoErro = `${id}-erro`
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      <select
        id={id}
        value={valor}
        onChange={(evento) => aoMudar(evento.target.value)}
        required={required}
        disabled={disabled}
        aria-invalid={erro ? true : undefined}
        aria-describedby={erro ? idDoErro : undefined}
      >
        {children}
      </select>
      <p id={idDoErro} className="campo-erro" aria-live="polite">
        {erro}
      </p>
    </div>
  )
}
