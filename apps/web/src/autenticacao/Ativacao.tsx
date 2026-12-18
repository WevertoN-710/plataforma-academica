import { Link, useNavigate } from 'react-router-dom'
import { ativarConta } from '../shared/api/identidade'
import { Aviso } from '../shared/ui/Aviso'
import { LinhaDagua } from '../shared/ui/CabecalhoDePagina'
import { useTitulo } from '../shared/ui/titulo'
import { FormularioDeNovaSenha } from './NovaSenha'
import { useTokenDoFragmento } from './tokenDoFragmento'

export function Ativacao() {
  useTitulo('Ativar conta')
  const navigate = useNavigate()
  const [token, descartarToken] = useTokenDoFragmento()

  return (
    <section className="cartao cartao-acesso">
      <LinhaDagua className="linha-dagua-cartao" />
      <p className="sobretitulo">IFPA · Campus Tucuruí</p>
      <h1>Ativar conta</h1>
      {token === null ? (
        <>
          <Aviso tipo="erro">Link de ativação inválido ou expirado.</Aviso>
          <p>Faça o cadastro de novo para receber outro link.</p>
          <Link to="/cadastro" className="botao botao-principal">
            Fazer novo cadastro
          </Link>
        </>
      ) : (
        <>
          <p>Defina a senha da sua conta. Depois disso, você já pode entrar.</p>
          <FormularioDeNovaSenha
            rotuloDoBotao="Ativar conta"
            enviar={(senha) => ativarConta(token, senha)}
            aoConcluir={({ mensagem }) => navigate('/entrar', { replace: true, state: { aviso: mensagem } })}
            aoFalhar={(erro) => {
              if (erro.status !== 400) return false
              descartarToken()
              return true
            }}
          />
        </>
      )}
    </section>
  )
}
