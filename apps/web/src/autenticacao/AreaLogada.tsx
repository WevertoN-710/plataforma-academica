import { useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMeuPerfil } from '../perfil/consultas'
import { ListaDeCompetencias, NomeDoCurso } from '../perfil/PerfilPublico'
import { ehErroDaApi } from '../shared/api/cliente'
import { encerrarTodasAsSessoes, sair, type Conta, type Papel } from '../shared/api/identidade'
import { useConta } from '../shared/sessao/sessao'
import { Aviso } from '../shared/ui/Aviso'
import { useTitulo } from '../shared/ui/titulo'

const NOMES_DOS_PAPEIS: Record<Papel, string> = {
  SERVIDOR: 'Servidor',
  COORDENACAO: 'Coordenação',
  ADMIN: 'Administração',
}

export function AreaLogada() {
  useTitulo('Minha conta')
  const { data: conta } = useConta()
  // Só aparece dentro da RotaProtegida, que já garantiu a conta.
  if (!conta) return null
  return (
    <section className="cartao">
      <h1>Minha conta</h1>
      <ResumoDoPerfil />
      <DadosDaConta conta={conta} />
      <Saida />
    </section>
  )
}

function ResumoDoPerfil() {
  const perfil = useMeuPerfil()
  if (perfil.isPending) {
    return <p role="status">Carregando o perfil…</p>
  }
  if (perfil.isError) {
    return <Aviso tipo="erro">{perfil.error.message}</Aviso>
  }
  if (perfil.data === null) {
    return (
      <div className="resumo-perfil">
        <Aviso tipo="info">Complete seu perfil para receber sugestões.</Aviso>
        <Link to="/perfil" className="botao botao-principal">
          Completar perfil
        </Link>
      </div>
    )
  }
  return (
    <div className="resumo-perfil">
      <h2 className="quebra-longa">{perfil.data.nomeExibicao}</h2>
      <NomeDoCurso curso={perfil.data.curso} />
      <ListaDeCompetencias competencias={perfil.data.competencias} />
      <Link to="/perfil">Editar perfil</Link>
    </div>
  )
}

function DadosDaConta({ conta }: { conta: Conta }) {
  const aluno = conta.tipoConta === 'ALUNO'
  return (
    <dl className="dados">
      <div>
        <dt>Tipo de conta</dt>
        <dd>{aluno ? 'Aluno' : 'Servidor'}</dd>
      </div>
      <div>
        <dt>{aluno ? 'Matrícula' : 'E-mail institucional'}</dt>
        <dd className="quebra-longa">{aluno ? conta.matricula : conta.email}</dd>
      </div>
      <div>
        <dt>Papéis</dt>
        <dd>
          {conta.papeis.length === 0
            ? 'Nenhum papel adicional'
            : conta.papeis.map((papel) => NOMES_DOS_PAPEIS[papel] ?? papel).join(', ')}
        </dd>
      </div>
    </dl>
  )
}

function Saida() {
  const queryClient = useQueryClient()
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  async function encerrar(acao: () => Promise<void>) {
    setErro(null)
    setEnviando(true)
    try {
      await acao()
    } catch (falha) {
      // 401: a sessão já tinha acabado, e o resultado é o mesmo de sair.
      if (!ehErroDaApi(falha, 401)) {
        setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível sair.')
        setEnviando(false)
        return
      }
    }
    // Nada da conta fica na memória da página: o cache inteiro sai, e a página recarrega.
    queryClient.clear()
    window.location.reload()
  }

  return (
    <div className="acoes">
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <button type="button" className="botao botao-principal" disabled={enviando} onClick={() => encerrar(sair)}>
        Sair
      </button>
      <button
        type="button"
        className="botao botao-secundario"
        disabled={enviando}
        aria-describedby="explicacao-encerrar-todas"
        onClick={() => encerrar(encerrarTodasAsSessoes)}
      >
        Encerrar todas as sessões
      </button>
      <p id="explicacao-encerrar-todas" className="campo-dica">
        Sai deste e de todos os outros aparelhos em que a sua conta estiver aberta.
      </p>
    </div>
  )
}
