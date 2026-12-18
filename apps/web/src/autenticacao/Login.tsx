import { useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { ehErroDaApi, formatarEspera } from '../shared/api/cliente'
import { entrar, type Conta } from '../shared/api/identidade'
import { CHAVE_DA_CONTA, useConta } from '../shared/sessao/sessao'
import { Aviso } from '../shared/ui/Aviso'
import { LinhaDagua } from '../shared/ui/CabecalhoDePagina'
import { Campo } from '../shared/ui/Campo'
import { useTitulo } from '../shared/ui/titulo'

const AVISO_DE_PERFIL_INCOMPLETO = 'Complete seu perfil para receber sugestões.'

// Sem perfil, a pessoa vai primeiro completá-lo: é ele que alimenta as sugestões.
function destinoDepoisDoLogin(conta: Conta) {
  return conta.perfilCompleto
    ? { caminho: '/', estado: undefined }
    : { caminho: '/perfil', estado: { aviso: AVISO_DE_PERFIL_INCOMPLETO } }
}

export function Login() {
  useTitulo('Entrar')
  const navigate = useNavigate()
  const location = useLocation()
  const queryClient = useQueryClient()
  const conta = useConta()
  const [identificador, setIdentificador] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  // Mensagem deixada pela ativação ou pela recuperação, ao trazer a pessoa para cá.
  const aviso = (location.state as { aviso?: string } | null)?.aviso

  if (conta.data) {
    const destino = destinoDepoisDoLogin(conta.data)
    return <Navigate to={destino.caminho} state={destino.estado} replace />
  }

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      const contaDaSessao = await entrar(identificador.trim(), senha)
      queryClient.setQueryData(CHAVE_DA_CONTA, contaDaSessao)
      const destino = destinoDepoisDoLogin(contaDaSessao)
      navigate(destino.caminho, { replace: true, state: destino.estado })
    } catch (falha) {
      setSenha('')
      if (ehErroDaApi(falha, 429) && falha.esperaEmSegundos !== null) {
        setErro(`Muitas tentativas. Aguarde ${formatarEspera(falha.esperaEmSegundos)} e tente novamente.`)
      } else {
        setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível entrar.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <section className="cartao cartao-acesso">
      <LinhaDagua className="linha-dagua-cartao" />
      <p className="sobretitulo">IFPA · Campus Tucuruí</p>
      <h1>Entrar</h1>
      <p className="acesso-apresentacao">
        Encontre projetos de pesquisa e extensão compatíveis com as suas competências.
      </p>
      {aviso && !erro && <Aviso tipo="sucesso">{aviso}</Aviso>}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <form onSubmit={aoEnviar} noValidate>
        <Campo
          rotulo="Matrícula ou e-mail institucional"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          required
          valor={identificador}
          aoMudar={setIdentificador}
        />
        <Campo
          rotulo="Senha"
          type="password"
          autoComplete="current-password"
          required
          valor={senha}
          aoMudar={setSenha}
        />
        <button type="submit" className="botao botao-principal" disabled={enviando}>
          {enviando ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
      <nav className="links-secundarios" aria-label="Outras opções">
        <Link to="/recuperar-senha">Esqueci minha senha</Link>
        <Link to="/cadastro">Criar conta</Link>
      </nav>
    </section>
  )
}
