import { Link } from 'react-router-dom'
import { useMeuPerfil } from '../perfil/consultas'
import { ListaDeCompetencias, NomeDoCurso } from '../perfil/PerfilPublico'
import { iniciais } from '../projetos/formatos'
import { Sugestoes } from '../projetos/Sugestoes'
import { encerrarTodasAsSessoes, type Conta, type Papel } from '../shared/api/identidade'
import { useSaida } from '../shared/sessao/saida'
import { useConta } from '../shared/sessao/sessao'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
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
  // Aluno: as sugestões são o assunto da página (h1); a conta e a explicação do cálculo vão
  // para a coluna lateral, depois da lista (h2).
  if (aluno) {
    return (
      <Sugestoes
        lateral={
          <aside className="lateral" aria-label="Sua conta e como calculamos">
            <section className="bloco-lateral" aria-labelledby="titulo-conta">
              <h2 id="titulo-conta">Minha conta</h2>
              <ResumoDoPerfil nivel={3} />
              <DadosDaConta conta={conta} />
              <Saida />
            </section>
            <ComoCalculamos />
          </aside>
        }
      />
    )
  }
  return (
    <div className="pagina">
      <CabecalhoDePagina idDoTitulo="titulo-conta" titulo="Minha conta" sobretitulo="Início">
        Seu perfil, os dados da conta e os atalhos para os seus projetos.
      </CabecalhoDePagina>
      <div className="pagina-corpo pagina-corpo-duas-colunas">
        <section className="folha" aria-labelledby="titulo-conta">
          <ResumoDoPerfil nivel={2} />
          <DadosDaConta conta={conta} />
          <Saida />
        </section>
        <aside className="lateral" aria-label="Atalhos">
          <section className="bloco-lateral bloco-lateral-areia" aria-labelledby="titulo-atalhos">
            <h2 id="titulo-atalhos">Atalhos</h2>
            <div className="acoes">
              <Link to="/meus-projetos" className="botao botao-principal">
                Ver meus projetos
              </Link>
              <Link to="/projetos/novo" className="botao botao-secundario">
                Publicar um projeto
              </Link>
            </div>
          </section>
        </aside>
      </div>
    </div>
  )
}

/** O cálculo da compatibilidade (coeficiente de Jaccard), com o exemplo do banner. */
function ComoCalculamos() {
  return (
    <section className="bloco-lateral bloco-lateral-areia" aria-labelledby="titulo-calculo">
      <h2 id="titulo-calculo">Como calculamos</h2>
      <p className="campo-dica">
        Competências em comum divididas pelo total de competências diferentes suas e do projeto.
      </p>
      <p className="formula">2 em comum ÷ 5 diferentes = 40%</p>
      <p className="campo-dica">Quanto mais competências você cadastrar, mais precisas ficam as sugestões.</p>
    </section>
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
      <div className="perfil-resumo">
        <span className="avatar" aria-hidden="true">
          {iniciais(perfil.data.nomeExibicao)}
        </span>
        <div>
          <Nome className="quebra-longa nome-no-resumo">{perfil.data.nomeExibicao}</Nome>
          <NomeDoCurso curso={perfil.data.curso} />
        </div>
      </div>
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
