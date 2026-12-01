import { Link, Outlet } from 'react-router-dom'

export function Layout() {
  return (
    <>
      <a className="pular-para-conteudo" href="#conteudo">
        Pular para o conteúdo
      </a>
      <header className="cabecalho">
        <Link to="/" className="marca">
          <img src="/favicon.svg" alt="" width="32" height="32" />
          <span>Rede Acadêmica Colaborativa</span>
        </Link>
      </header>
      <main id="conteudo" className="conteudo" tabIndex={-1}>
        <Outlet />
      </main>
    </>
  )
}
