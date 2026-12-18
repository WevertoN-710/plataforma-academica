import { useRef, useState, type FormEvent, type KeyboardEvent } from 'react'
import { Link } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import { cadastrarAluno, cadastrarServidor } from '../shared/api/identidade'
import { Aviso } from '../shared/ui/Aviso'
import { LinhaDagua } from '../shared/ui/CabecalhoDePagina'
import { Campo, type PropsDoCampo } from '../shared/ui/Campo'
import { useTitulo } from '../shared/ui/titulo'

type Aba = 'aluno' | 'servidor'
const ABAS: { id: Aba; rotulo: string }[] = [
  { id: 'aluno', rotulo: 'Aluno' },
  { id: 'servidor', rotulo: 'Servidor' },
]

export function Cadastro() {
  useTitulo('Criar conta')
  const [aba, setAba] = useState<Aba>('aluno')
  const botoes = useRef<Record<Aba, HTMLButtonElement | null>>({ aluno: null, servidor: null })

  // Abas no padrão ARIA: setas, Home e End trocam de aba e levam o foco junto.
  function aoTeclar(evento: KeyboardEvent) {
    const atual = ABAS.findIndex((item) => item.id === aba)
    const destinos: Record<string, number> = {
      ArrowRight: (atual + 1) % ABAS.length,
      ArrowLeft: (atual - 1 + ABAS.length) % ABAS.length,
      Home: 0,
      End: ABAS.length - 1,
    }
    if (!(evento.key in destinos)) return
    evento.preventDefault()
    const proxima = ABAS[destinos[evento.key]].id
    setAba(proxima)
    botoes.current[proxima]?.focus()
  }

  return (
    <section className="cartao cartao-acesso">
      <LinhaDagua className="linha-dagua-cartao" />
      <p className="sobretitulo">IFPA · Campus Tucuruí</p>
      <h1>Criar conta</h1>
      <div role="tablist" aria-label="Tipo de conta" className="abas" onKeyDown={aoTeclar}>
        {ABAS.map((item) => (
          <button
            key={item.id}
            ref={(elemento) => {
              botoes.current[item.id] = elemento
            }}
            type="button"
            role="tab"
            id={`aba-${item.id}`}
            aria-controls={`painel-${item.id}`}
            aria-selected={aba === item.id}
            tabIndex={aba === item.id ? 0 : -1}
            onClick={() => setAba(item.id)}
          >
            {item.rotulo}
          </button>
        ))}
      </div>
      <div role="tabpanel" id={`painel-${aba}`} aria-labelledby={`aba-${aba}`} className="painel">
        {aba === 'aluno' ? (
          <FormularioDeCadastro
            key="aluno"
            rotulo="Matrícula"
            dica="Só os números. O link de ativação vai para o seu e-mail institucional de aluno."
            atributos={{ inputMode: 'numeric', autoComplete: 'off' }}
            erroDeFormato="Matrícula inválida. Confira os números e tente de novo."
            enviar={cadastrarAluno}
          />
        ) : (
          <FormularioDeCadastro
            key="servidor"
            rotulo="E-mail institucional"
            dica="O e-mail que termina em @ifpa.edu.br. O link de ativação vai para ele."
            atributos={{
              type: 'email',
              inputMode: 'email',
              autoComplete: 'email',
              autoCapitalize: 'none',
              spellCheck: false,
            }}
            erroDeFormato="Use o seu e-mail institucional, terminado em @ifpa.edu.br."
            enviar={cadastrarServidor}
          />
        )}
      </div>
      <nav className="links-secundarios" aria-label="Outras opções">
        <Link to="/entrar">Já tenho conta</Link>
      </nav>
    </section>
  )
}

type Props = {
  rotulo: string
  dica: string
  atributos: Partial<Omit<PropsDoCampo, 'rotulo' | 'valor' | 'aoMudar' | 'dica' | 'erro'>>
  /** Mensagem para 400: a API recusou o formato. */
  erroDeFormato: string
  enviar: (valor: string) => Promise<{ mensagem: string }>
}

function FormularioDeCadastro({ rotulo, dica, atributos, erroDeFormato, enviar }: Props) {
  const [valor, setValor] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [resposta, setResposta] = useState<string | null>(null)
  const [erroDoCampo, setErroDoCampo] = useState<string | null>(null)
  const [erroGeral, setErroGeral] = useState<string | null>(null)

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErroDoCampo(null)
    setErroGeral(null)
    if (!valor.trim()) {
      setErroDoCampo(`Preencha o campo ${rotulo}.`)
      return
    }
    setEnviando(true)
    try {
      setResposta((await enviar(valor.trim())).mensagem)
    } catch (falha) {
      if (ehErroDaApi(falha, 400)) {
        setErroDoCampo(erroDeFormato)
      } else {
        setErroGeral(ehErroDaApi(falha) ? falha.message : 'Não foi possível atender ao pedido.')
      }
    } finally {
      setEnviando(false)
    }
  }

  if (resposta) {
    return (
      <>
        <Aviso tipo="sucesso">{resposta}</Aviso>
        <p>
          Abra o e-mail e siga o link para definir a sua senha. Se não o encontrar, confira a pasta
          de spam.
        </p>
      </>
    )
  }

  return (
    <form onSubmit={aoEnviar} noValidate>
      {erroGeral && <Aviso tipo="erro">{erroGeral}</Aviso>}
      <Campo
        rotulo={rotulo}
        required
        valor={valor}
        aoMudar={setValor}
        dica={dica}
        erro={erroDoCampo}
        {...atributos}
      />
      <button type="submit" className="botao botao-principal" disabled={enviando}>
        {enviando ? 'Enviando…' : 'Cadastrar'}
      </button>
    </form>
  )
}
