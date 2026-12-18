import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import { tamanhoDoTexto } from '../shared/api/perfil'
import {
  buscarEquipe,
  buscarProjeto,
  encerrarProjeto,
  formatarData,
  MENSAGEM_MAXIMA,
  NOMES_DAS_MODALIDADES,
  solicitarIngresso,
  type ProjetoDetalhado,
} from '../shared/api/projetos'
import { useConta } from '../shared/sessao/sessao'
import { AreaDeTexto } from '../shared/ui/AreaDeTexto'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Esqueleto } from '../shared/ui/Estados'
import { PaginaNaoEncontrada } from '../shared/ui/PaginaNaoEncontrada'
import { useTitulo } from '../shared/ui/titulo'
import { CompetenciasDoProjeto, Situacao, SituacaoDoProjeto } from './componentes'
import { iniciais, textoDasVagas } from './formatos'

export function DetalheDoProjeto() {
  const { id = '' } = useParams()
  const projeto = useQuery({ queryKey: ['projeto', id], queryFn: () => buscarProjeto(id) })
  useTitulo(projeto.data ? projeto.data.titulo : 'Projeto')

  if (projeto.isSuccess && projeto.data === null) {
    return (
      <PaginaNaoEncontrada
        titulo="Projeto não encontrado"
        mensagem="O projeto não existe ou foi removido."
        link={{ para: '/projetos', texto: 'Ver todos os projetos' }}
      />
    )
  }
  if (projeto.data) return <Detalhe projeto={projeto.data} />
  return (
    <div className="pagina">
      <CabecalhoDePagina titulo="Projeto" voltar={VOLTAR} />
      <div className="pagina-corpo">
        {projeto.isPending && <Esqueleto rotulo="Carregando o projeto…" quantidade={2} />}
        {projeto.isError && <Aviso tipo="erro">{projeto.error.message}</Aviso>}
      </div>
    </div>
  )
}

const VOLTAR = { para: '/projetos', texto: 'Todos os projetos' }

function Detalhe({ projeto }: { projeto: ProjetoDetalhado }) {
  const { data: conta } = useConta()
  const aluno = conta?.tipoConta === 'ALUNO'
  const exigidas = projeto.competencias.length
  const comuns = projeto.competenciasEmComum.length

  return (
    <div className="pagina">
      <CabecalhoDePagina
        titulo={projeto.titulo}
        voltar={VOLTAR}
        sobretitulo={
          <>
            <span>{NOMES_DAS_MODALIDADES[projeto.modalidade]}</span>
            <span aria-hidden="true"> · </span>
            <span>{projeto.area}</span>
            {projeto.status === 'ENCERRADA' && <span className="so-leitor"> · Inscrições encerradas</span>}
          </>
        }
      >
        Publicado por{' '}
        <Link to={`/perfis/${projeto.autor.usuarioId}`}>{projeto.autor.nomeExibicao ?? 'Servidor'}</Link>
        {projeto.orientadorNome && projeto.orientadorNome !== projeto.autor.nomeExibicao && (
          <> · Orientação de {projeto.orientadorNome}</>
        )}
        <SituacaoDoProjeto encerrado={projeto.status === 'ENCERRADA'} vagasRestantes={projeto.vagasRestantes} />
      </CabecalhoDePagina>
      <div className="pagina-corpo pagina-corpo-duas-colunas">
        <div className="folha">
          <h2>Sobre o projeto</h2>
          <p className="texto-livre">{projeto.descricao}</p>

          <h2>Competências exigidas</h2>
          {aluno && (
            <div className="resumo-compatibilidade">
              <p>
                {comuns === 0
                  ? 'Você ainda não tem nenhuma das competências exigidas no seu perfil.'
                  : `Você tem ${comuns} de ${exigidas} competências exigidas.`}
              </p>
              {exigidas > 0 && (
                <span className="medidor" aria-hidden="true">
                  <span className="medidor-preenchido" style={{ width: `${(comuns / exigidas) * 100}%` }} />
                </span>
              )}
            </div>
          )}
          {/* O destaque "você tem" só faz sentido para quem pode se candidatar. */}
          <CompetenciasDoProjeto
            competencias={projeto.competencias}
            emComum={aluno ? projeto.competenciasEmComum : []}
          />
          {projeto.meuPapel && <Equipe projetoId={projeto.id} />}
        </div>

        <aside className="lateral" aria-label="Vagas e inscrição">
          <section className="bloco-lateral" aria-labelledby="titulo-vagas">
            <h2 id="titulo-vagas">Vagas e prazo</h2>
            <dl className="dados dados-grade">
              <div className="dado-destaque">
                <dt>Vagas</dt>
                <dd className="numero">{textoDasVagas(projeto.vagasRestantes, projeto.vagas)}</dd>
              </div>
              {projeto.inscricoesAte && (
                <div>
                  <dt>Inscrições até</dt>
                  <dd className="numero">{formatarData(projeto.inscricoesAte)}</dd>
                </div>
              )}
            </dl>
          </section>
          {aluno && !projeto.meuPapel && <Solicitar projeto={projeto} />}
          {projeto.meuPapel === 'AUTOR' && <AcoesDoAutor projeto={projeto} />}
        </aside>
      </div>
    </div>
  )
}

function Solicitar({ projeto }: { projeto: ProjetoDetalhado }) {
  const queryClient = useQueryClient()
  const [mensagem, setMensagem] = useState('')
  const [erro, setErro] = useState<string | null>(null)
  const [erroDaMensagem, setErroDaMensagem] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [enviada, setEnviada] = useState(false)
  const solicitacao = projeto.minhaSolicitacao
  const caracteres = tamanhoDoTexto(mensagem.trim())

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErro(null)
    if (caracteres > MENSAGEM_MAXIMA) {
      setErroDaMensagem(`A mensagem deve ter no máximo ${MENSAGEM_MAXIMA} caracteres.`)
      return
    }
    setErroDaMensagem(null)
    setEnviando(true)
    try {
      await solicitarIngresso(projeto.id, mensagem)
      setEnviada(true)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['projeto', projeto.id] }),
        queryClient.invalidateQueries({ queryKey: ['minhas-solicitacoes'] }),
      ])
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível enviar a solicitação.')
    } finally {
      setEnviando(false)
    }
  }

  if (solicitacao?.status === 'PENDENTE') {
    return (
      <div className="bloco">
        {enviada && <Aviso tipo="sucesso">Solicitação enviada. O responsável pelo projeto vai responder.</Aviso>}
        <p>
          Sua solicitação: <Situacao status="PENDENTE" />
        </p>
        <Link to="/minhas-solicitacoes">Ver minhas solicitações</Link>
      </div>
    )
  }
  if (!projeto.aceitaSolicitacoes) {
    return (
      <div className="bloco">
        {solicitacao && (
          <p>
            Sua última solicitação: <Situacao status={solicitacao.status} />
          </p>
        )}
        <p>As inscrições deste projeto estão encerradas.</p>
      </div>
    )
  }
  return (
    <form className="bloco bloco-destaque" onSubmit={aoEnviar} noValidate>
      <h2>Quer participar?</h2>
      {solicitacao && (
        <p>
          Sua última solicitação: <Situacao status={solicitacao.status} />
        </p>
      )}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <AreaDeTexto
        rotulo="Mensagem para o responsável (opcional)"
        rows={4}
        valor={mensagem}
        aoMudar={setMensagem}
        erro={erroDaMensagem}
        dica={
          <span className={caracteres > MENSAGEM_MAXIMA ? 'contador-excedido' : undefined}>
            {caracteres} de {MENSAGEM_MAXIMA} caracteres
          </span>
        }
      />
      <button type="submit" className="botao botao-principal" disabled={enviando}>
        {enviando ? 'Enviando…' : 'Solicitar ingresso'}
      </button>
    </form>
  )
}

function AcoesDoAutor({ projeto }: { projeto: ProjetoDetalhado }) {
  const queryClient = useQueryClient()
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function encerrar() {
    setErro(null)
    setEnviando(true)
    try {
      await encerrarProjeto(projeto.id)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['projeto', projeto.id] }),
        queryClient.invalidateQueries({ queryKey: ['meus-projetos'] }),
        queryClient.invalidateQueries({ queryKey: ['projetos'] }),
      ])
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível encerrar as inscrições.')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="bloco acoes">
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <Link to="/meus-projetos" className="botao botao-principal">
        Ver solicitações
      </Link>
      {projeto.status === 'ABERTA' && (
        <button type="button" className="botao botao-secundario" disabled={enviando} onClick={encerrar}>
          Encerrar inscrições
        </button>
      )}
    </div>
  )
}

/** Só para participantes, com o contato institucional de cada um (RN-15). */
function Equipe({ projetoId }: { projetoId: string }) {
  const equipe = useQuery({ queryKey: ['equipe', projetoId], queryFn: () => buscarEquipe(projetoId) })
  return (
    <div className="bloco">
      <h2>Equipe</h2>
      {equipe.isPending && <p role="status">Carregando a equipe…</p>}
      {equipe.isError && <Aviso tipo="erro">{equipe.error.message}</Aviso>}
      {equipe.data && (
        <ul className="lista-equipe" aria-label="Equipe">
          {equipe.data.map((membro) => (
            <li key={membro.usuarioId} className="membro">
              <span className="membro-iniciais" aria-hidden="true">
                {iniciais(membro.nomeExibicao)}
              </span>
              <span className="membro-dados">
                <strong className="quebra-longa">{membro.nomeExibicao ?? 'Sem perfil'}</strong>
                <span className={membro.papel === 'AUTOR' ? 'membro-papel membro-papel-autor' : 'membro-papel'}>
                  {membro.papel === 'AUTOR' ? ' · Responsável' : ' · Membro'}
                </span>
                {membro.email && (
                  <a className="quebra-longa membro-email" href={`mailto:${membro.email}`}>
                    {membro.email}
                  </a>
                )}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
