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
import { useTitulo } from '../shared/ui/titulo'
import { CompetenciasDoProjeto, Situacao } from './componentes'
import { textoDasVagas } from './formatos'

export function DetalheDoProjeto() {
  const { id = '' } = useParams()
  const projeto = useQuery({ queryKey: ['projeto', id], queryFn: () => buscarProjeto(id) })
  useTitulo(projeto.data ? projeto.data.titulo : 'Projeto')

  return (
    <section className="cartao cartao-largo">
      {projeto.isPending && <p role="status">Carregando…</p>}
      {projeto.isError && <Aviso tipo="erro">{projeto.error.message}</Aviso>}
      {projeto.isSuccess && projeto.data === null && (
        <>
          <h1>Projeto não encontrado</h1>
          <p>O projeto não existe ou foi removido.</p>
        </>
      )}
      {projeto.data && <Detalhe projeto={projeto.data} />}
      <Link to="/projetos">Ver todos os projetos</Link>
    </section>
  )
}

function Detalhe({ projeto }: { projeto: ProjetoDetalhado }) {
  const { data: conta } = useConta()
  const aluno = conta?.tipoConta === 'ALUNO'
  const exigidas = projeto.competencias.length
  const comuns = projeto.competenciasEmComum.length

  return (
    <>
      <h1 className="quebra-longa">{projeto.titulo}</h1>
      <p className="projeto-meta">
        {NOMES_DAS_MODALIDADES[projeto.modalidade]} · {projeto.area}
        {projeto.status === 'ENCERRADA' && ' · Inscrições encerradas'}
      </p>
      <dl className="dados">
        <div>
          <dt>Publicado por</dt>
          <dd className="quebra-longa">
            <Link to={`/perfis/${projeto.autor.usuarioId}`}>{projeto.autor.nomeExibicao ?? 'Servidor'}</Link>
          </dd>
        </div>
        {projeto.orientadorNome && (
          <div>
            <dt>Orientação</dt>
            <dd className="quebra-longa">{projeto.orientadorNome}</dd>
          </div>
        )}
        <div>
          <dt>Vagas</dt>
          <dd>{textoDasVagas(projeto.vagasRestantes, projeto.vagas)}</dd>
        </div>
        {projeto.inscricoesAte && (
          <div>
            <dt>Inscrições até</dt>
            <dd>{formatarData(projeto.inscricoesAte)}</dd>
          </div>
        )}
      </dl>
      <p className="texto-livre">{projeto.descricao}</p>

      <h2>Competências exigidas</h2>
      {aluno && (
        <p className="campo-dica">
          {comuns === 0
            ? 'Você ainda não tem nenhuma das competências exigidas no seu perfil.'
            : `Você tem ${comuns} de ${exigidas} competências exigidas.`}
        </p>
      )}
      <CompetenciasDoProjeto competencias={projeto.competencias} emComum={projeto.competenciasEmComum} />

      {aluno && !projeto.meuPapel && <Solicitar projeto={projeto} />}
      {projeto.meuPapel === 'AUTOR' && <AcoesDoAutor projeto={projeto} />}
      {projeto.meuPapel && <Equipe projetoId={projeto.id} />}
    </>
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
    <form className="bloco" onSubmit={aoEnviar} noValidate>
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
        <ul className="lista-simples" aria-label="Equipe">
          {equipe.data.map((membro) => (
            <li key={membro.usuarioId}>
              <strong className="quebra-longa">{membro.nomeExibicao ?? 'Sem perfil'}</strong>
              {membro.papel === 'AUTOR' ? ' · Responsável' : ' · Membro'}
              {membro.email && (
                <>
                  <br />
                  <a className="quebra-longa" href={`mailto:${membro.email}`}>
                    {membro.email}
                  </a>
                </>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
