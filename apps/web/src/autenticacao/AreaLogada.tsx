import { Link } from 'react-router-dom'
import { useMeuPerfil } from '../perfil/consultas'
import { ListaDeCompetencias, NomeDoCurso } from '../perfil/PerfilPublico'
import { Sugestoes } from '../projetos/Sugestoes'
import { encerrarTodasAsSessoes, type Conta, type Papel } from '../shared/api/identidade'
import { useSaida } from '../shared/sessao/saida'
import { useConta } from '../shared/sessao/sessao'
import { Aviso } from '../shared/ui/Aviso'
import { useTitulo } from '../shared/ui/titulo'

const NOMES_DOS_PAPEIS: Record<Papel, string> = {
  SERVIDOR: 'Servidor',
  COORDENACAO: 'Coordenação',
  ADMIN: 'Administração',
}

export function AreaLogada() {
  const { data: conta } = useConta()
  const aluno = conta?.tipoConta === 'ALUNO'
  useTitulo(aluno ? 'Início' : 'Minha conta')
  // Só aparece dentro da RotaProtegida, que já garantiu a conta.
  if (!conta) return null
  // Aluno: as sugestões são o assunto da página (h1) e a conta vira um cartão secundário (h2).
  const Titulo = aluno ? 'h2' : 'h1'
  return (
    <div className="pilha">
      {aluno && <Sugestoes />}
      <section className={aluno ? 'cartao cartao-largo cartao-secundario' : 'cartao'} aria-labelledby="titulo-conta">
        <Titulo id="titulo-conta">Minha conta</Titulo>
        <ResumoDoPerfil nivel={aluno ? 3 : 2} />
        <DadosDaConta conta={conta} />
        <Saida />
      </section>
    </div>
  )
}

function ResumoDoPerfil({ nivel }: { nivel: 2 | 3 }) {
  const Nome = nivel === 2 ? 'h2' : 'h3'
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
      <Nome className="quebra-longa nome-no-resumo">{perfil.data.nomeExibicao}</Nome>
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
  const { encerrar, enviando, erro } = useSaida()

  return (
    <div className="acoes">
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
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
        Sai deste e de todos os outros aparelhos em que a sua conta estiver aberta. Para sair só deste,
        use Sair, no alto da página.
      </p>
    </div>
  )
}
