import { Link, NavLink, Outlet } from 'react-router-dom'
import { sair, type Conta } from '../api/identidade'
import { useSaida } from '../sessao/saida'
import { useContaJaCarregada } from '../sessao/sessao'

export function Layout() {
  const { data: conta } = useContaJaCarregada()
  return (
    <>
      <a className="pular-para-conteudo" href="#conteudo">
        Pular para o conteúdo
      </a>
      <header className={conta ? 'cabecalho cabecalho-com-navegacao' : 'cabecalho'}>
        <Link to="/" className="marca">
          <img src="/favicon.svg" alt="" width="32" height="32" />
          <span className="marca-textos">
            <span className="marca-nome">MergeP2P: Rede Acadêmica Colaborativa</span>
            <span className="marca-campus">IFPA · Campus Tucuruí</span>
          </span>
        </Link>
        {conta && <Navegacao conta={conta} />}
      </header>
      <main id="conteudo" className="conteudo" tabIndex={-1}>
        <Outlet />
      </main>
    </>
  )
}

/** Navegação principal, conforme o tipo de conta. */
function Navegacao({ conta }: { conta: Conta }) {
  const { encerrar, enviando, erro } = useSaida()
  const aluno = conta.tipoConta === 'ALUNO'
  return (
    <nav className="navegacao" aria-label="Principal">
      <ul>
        <li>
          <NavLink to="/projetos" end>
            Projetos
          </NavLink>
        </li>
        {aluno ? (
          <li>
            <NavLink to="/minhas-solicitacoes">Minhas solicitações</NavLink>
          </li>
        ) : (
          <>
            <li>
              <NavLink to="/meus-projetos">Meus projetos</NavLink>
            </li>
            <li>
              <NavLink to="/projetos/novo">Publicar projeto</NavLink>
            </li>
          </>
        )}
        <li>
          <NavLink to="/perfil">Perfil</NavLink>
        </li>
        <li>
          <button type="button" className="navegacao-sair" disabled={enviando} onClick={() => encerrar(sair)}>
            Sair
          </button>
        </li>
      </ul>
      {erro && (
        <p className="navegacao-erro" role="alert">
          {erro}
        </p>
      )}
    </nav>
  )
}
