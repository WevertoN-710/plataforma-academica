import { useState, type FormEvent } from 'react'
import { ehErroDaApi, type ErroDaApi } from '../shared/api/cliente'
import { Aviso } from '../shared/ui/Aviso'
import { Campo } from '../shared/ui/Campo'

// Mesmos limites da PoliticaDeSenha no backend, que continua sendo quem decide.
const TAMANHO_MINIMO = 12
const TAMANHO_MAXIMO = 128

function RegrasDeSenha() {
  return (
    <ul className="regras">
      <li>
        Entre {TAMANHO_MINIMO} e {TAMANHO_MAXIMO} caracteres. Uma frase com algumas palavras é
        fácil de lembrar e difícil de adivinhar.
      </li>
      <li>Não pode estar entre as senhas mais usadas.</li>
      <li>Não pode conter a sua matrícula nem partes do seu e-mail.</li>
    </ul>
  )
}

type Props<T> = {
  rotuloDoBotao: string
  enviar: (senha: string) => Promise<T>
  aoConcluir: (resultado: T) => void
  /** Trata erros da API que não sejam de senha (422). Devolve `true` se tratou. */
  aoFalhar?: (erro: ErroDaApi) => boolean
}

/** Senha nova com confirmação. Usado na ativação e na recuperação. */
export function FormularioDeNovaSenha<T>({ rotuloDoBotao, enviar, aoConcluir, aoFalhar }: Props<T>) {
  const [senha, setSenha] = useState('')
  const [confirmacao, setConfirmacao] = useState('')
  const [erroDaSenha, setErroDaSenha] = useState<string | null>(null)
  const [erroDaConfirmacao, setErroDaConfirmacao] = useState<string | null>(null)
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErroGeral(null)
    const tamanho = [...senha].length
    const erroDeTamanho =
      tamanho < TAMANHO_MINIMO || tamanho > TAMANHO_MAXIMO
        ? `A senha deve ter entre ${TAMANHO_MINIMO} e ${TAMANHO_MAXIMO} caracteres.`
        : null
    const erroDeConfirmacao = senha !== confirmacao ? 'As duas senhas não são iguais.' : null
    setErroDaSenha(erroDeTamanho)
    setErroDaConfirmacao(erroDeConfirmacao)
    if (erroDeTamanho || erroDeConfirmacao) return

    setEnviando(true)
    try {
      aoConcluir(await enviar(senha))
    } catch (erro) {
      if (ehErroDaApi(erro, 422)) {
        setErroDaSenha(erro.message)
      } else if (!(ehErroDaApi(erro) && aoFalhar?.(erro))) {
        setErroGeral(ehErroDaApi(erro) ? erro.message : 'Não foi possível atender ao pedido.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={aoEnviar} noValidate>
      {erroGeral && <Aviso tipo="erro">{erroGeral}</Aviso>}
      <Campo
        rotulo="Nova senha"
        type="password"
        autoComplete="new-password"
        required
        valor={senha}
        aoMudar={setSenha}
        dica={<RegrasDeSenha />}
        erro={erroDaSenha}
      />
      <Campo
        rotulo="Confirme a nova senha"
        type="password"
        autoComplete="new-password"
        required
        valor={confirmacao}
        aoMudar={setConfirmacao}
        erro={erroDaConfirmacao}
      />
      <button type="submit" className="botao botao-principal" disabled={enviando}>
        {enviando ? 'Enviando…' : rotuloDoBotao}
      </button>
    </form>
  )
}
