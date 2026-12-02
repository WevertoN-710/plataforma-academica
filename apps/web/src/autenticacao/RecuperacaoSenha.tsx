import { useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import { confirmarRecuperacao, solicitarRecuperacao } from '../shared/api/identidade'
import { CHAVE_DA_CONTA } from '../shared/sessao/sessao'
import { Aviso } from '../shared/ui/Aviso'
import { LinhaDagua } from '../shared/ui/CabecalhoDePagina'
import { Campo } from '../shared/ui/Campo'
import { useTitulo } from '../shared/ui/titulo'
import { FormularioDeNovaSenha } from './NovaSenha'
import { useTokenDoFragmento } from './tokenDoFragmento'

export function RecuperacaoSenha() {
  useTitulo('Recuperar senha')
  const [token, descartarToken] = useTokenDoFragmento()
  const [linkRecusado, setLinkRecusado] = useState(false)

  return (
    <section className="cartao cartao-acesso">
      <LinhaDagua className="linha-dagua-cartao" />
      <p className="sobretitulo">IFPA · Campus Tucuruí</p>
      <h1>Recuperar senha</h1>
      {token === null ? (
        <PedidoDeLink linkRecusado={linkRecusado} />
      ) : (
        <NovaSenhaPeloLink
          token={token}
          aoRecusarLink={() => {
            setLinkRecusado(true)
            descartarToken()
          }}
        />
      )}
    </section>
  )
}

function PedidoDeLink({ linkRecusado }: { linkRecusado: boolean }) {
  const [identificador, setIdentificador] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [resposta, setResposta] = useState<string | null>(null)
  const [erroDoCampo, setErroDoCampo] = useState<string | null>(null)
  const [erroGeral, setErroGeral] = useState<string | null>(null)

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErroDoCampo(null)
    setErroGeral(null)
    if (!identificador.trim()) {
      setErroDoCampo('Informe a matrícula ou o e-mail institucional.')
      return
    }
    setEnviando(true)
    try {
      setResposta((await solicitarRecuperacao(identificador.trim())).mensagem)
    } catch (falha) {
      setErroGeral(ehErroDaApi(falha) ? falha.message : 'Não foi possível atender ao pedido.')
    } finally {
      setEnviando(false)
    }
  }

  if (resposta) {
    return (
      <>
        <Aviso tipo="sucesso">{resposta}</Aviso>
        <p>O link vale por 30 minutos. Abra-o neste navegador para escolher a nova senha.</p>
        <p>Se pedir outro link, só o mais recente vai funcionar.</p>
        <Link to="/entrar">Voltar para o login</Link>
      </>
    )
  }

  return (
    <>
      {linkRecusado && (
        <Aviso tipo="erro">Link de recuperação inválido ou expirado. Peça um novo abaixo.</Aviso>
      )}
      {erroGeral && <Aviso tipo="erro">{erroGeral}</Aviso>}
      <p>
        Informe a sua matrícula ou o seu e-mail institucional. Enviaremos um link para escolher
        uma nova senha.
      </p>
      <form onSubmit={aoEnviar} noValidate>
        <Campo
          rotulo="Matrícula ou e-mail institucional"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          required
          valor={identificador}
          aoMudar={setIdentificador}
          erro={erroDoCampo}
        />
        <button type="submit" className="botao botao-principal" disabled={enviando}>
          {enviando ? 'Enviando…' : 'Enviar link'}
        </button>
      </form>
      <nav className="links-secundarios" aria-label="Outras opções">
        <Link to="/entrar">Voltar para o login</Link>
      </nav>
    </>
  )
}

function NovaSenhaPeloLink({ token, aoRecusarLink }: { token: string; aoRecusarLink: () => void }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  return (
    <>
      <p>Escolha a nova senha. As sessões abertas com a senha antiga serão encerradas.</p>
      <FormularioDeNovaSenha
        rotuloDoBotao="Redefinir senha"
        enviar={(senha) => confirmarRecuperacao(token, senha)}
        aoConcluir={() => {
          // A recuperação encerra todas as sessões da conta, inclusive uma aberta aqui.
          queryClient.removeQueries({ queryKey: CHAVE_DA_CONTA })
          navigate('/entrar', {
            replace: true,
            state: { aviso: 'Senha redefinida. Entre com a nova senha.' },
          })
        }}
        aoFalhar={(erro) => {
          if (erro.status !== 400) return false
          aoRecusarLink()
          return true
        }}
      />
    </>
  )
}
