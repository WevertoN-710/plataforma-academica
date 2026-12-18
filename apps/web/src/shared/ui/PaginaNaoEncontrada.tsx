import { Link } from 'react-router-dom'
import { CabecalhoDePagina } from './CabecalhoDePagina'
import { EstadoVazio } from './Estados'

/**
 * Página ou recurso que não existe, ou que a conta não pode ver (a regra do projeto é
 * responder "não encontrado", nunca "proibido").
 */
export function PaginaNaoEncontrada({
  titulo = 'Página não encontrada',
  mensagem,
  link = { para: '/', texto: 'Ir para o início' },
}: {
  titulo?: string
  mensagem: string
  link?: { para: string; texto: string }
}) {
  return (
    <div className="pagina">
      <CabecalhoDePagina titulo={titulo} sobretitulo="Nada por aqui" />
      <div className="pagina-corpo">
        <EstadoVazio
          titulo={mensagem}
          acao={
            <Link to={link.para} className="botao botao-principal">
              {link.texto}
            </Link>
          }
        />
      </div>
    </div>
  )
}
