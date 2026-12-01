import { useId, type ReactNode, type TextareaHTMLAttributes } from 'react'

type Props = Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'id' | 'onChange' | 'value'> & {
  rotulo: string
  valor: string
  aoMudar: (valor: string) => void
  /** Orientação permanente, mostrada abaixo do campo (por exemplo, o contador). */
  dica?: ReactNode
  erro?: string | null
}

/** Como o `Campo`, para texto de várias linhas. */
export function AreaDeTexto({ rotulo, valor, aoMudar, dica, erro, ...atributos }: Props) {
  const id = useId()
  const idDaDica = `${id}-dica`
  const idDoErro = `${id}-erro`
  const descricao = [dica ? idDaDica : null, erro ? idDoErro : null].filter(Boolean).join(' ')
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      <textarea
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
