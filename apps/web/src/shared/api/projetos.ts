import { ehErroDaApi, requisitar } from './cliente'
import type { Competencia } from './perfil'

export type Modalidade = 'PESQUISA' | 'EXTENSAO'
export type StatusProjeto = 'ABERTA' | 'ENCERRADA'
export type StatusSolicitacao = 'PENDENTE' | 'ACEITA' | 'RECUSADA' | 'CANCELADA'
export type PapelNaEquipe = 'AUTOR' | 'MEMBRO'

export const NOMES_DAS_MODALIDADES: Record<Modalidade, string> = {
  PESQUISA: 'Pesquisa',
  EXTENSAO: 'Extensão',
}

export const NOMES_DAS_SITUACOES: Record<StatusSolicitacao, string> = {
  PENDENTE: 'Pendente',
  ACEITA: 'Aceita',
  RECUSADA: 'Recusada',
  CANCELADA: 'Cancelada',
}

/** Limites conferidos também pela API. */
export const MAXIMO_DE_COMPETENCIAS_DO_PROJETO = 10
export const TITULO_MINIMO = 5
export const TITULO_MAXIMO = 120
export const DESCRICAO_MAXIMA = 2000
export const VAGAS_MAXIMAS = 20
export const ORIENTADOR_MAXIMO = 80
export const MENSAGEM_MAXIMA = 500

export interface ProjetoResumido {
  id: string
  titulo: string
  modalidade: Modalidade
  area: string
  vagas: number
  vagasRestantes: number
  aceitaSolicitacoes: boolean
  /** AAAA-MM-DD; `null` sem prazo. */
  inscricoesAte: string | null
  criadoEm: string
  competencias: Competencia[]
}

export interface Pagina<T> {
  itens: T[]
  pagina: number
  totalDePaginas: number
}

export interface Solicitacao {
  id: string
  status: StatusSolicitacao
  mensagem: string | null
  criadaEm: string
  respondidaEm: string | null
}

export interface ProjetoDetalhado {
  id: string
  titulo: string
  descricao: string
  modalidade: Modalidade
  area: string
  orientadorNome: string | null
  status: StatusProjeto
  vagas: number
  vagasRestantes: number
  inscricoesAte: string | null
  aceitaSolicitacoes: boolean
  criadoEm: string
  autor: { usuarioId: string; nomeExibicao: string | null }
  competencias: Competencia[]
  competenciasEmComum: Competencia[]
  /** `null` se não participa. */
  meuPapel: PapelNaEquipe | null
  /** A mais recente; `null` se nunca solicitou. */
  minhaSolicitacao: Solicitacao | null
}

export interface MeuProjeto {
  id: string
  titulo: string
  modalidade: Modalidade
  area: string
  status: StatusProjeto
  vagas: number
  vagasRestantes: number
  aceitaSolicitacoes: boolean
  pendentes: number
  criadoEm: string
}

/** Solicitação vista pelo autor: sem matrícula nem e-mail. */
export interface SolicitacaoRecebida extends Solicitacao {
  solicitante: {
    usuarioId: string
    nomeExibicao: string | null
    curso: string | null
    competencias: Competencia[]
  }
}

export interface MinhaSolicitacao extends Solicitacao {
  oportunidade: { id: string; titulo: string }
}

export interface MembroDaEquipe {
  usuarioId: string
  nomeExibicao: string | null
  papel: PapelNaEquipe
  email: string | null
}

export interface NovoProjeto {
  titulo: string
  descricao: string
  modalidade: Modalidade
  area: string
  orientadorNome: string
  vagas: number
  inscricoesAte: string | null
  competencias: string[]
}

export function listarProjetos(busca: string, area: string, pagina: number) {
  const parametros = new URLSearchParams()
  if (busca) parametros.set('busca', busca)
  if (area) parametros.set('area', area)
  if (pagina > 0) parametros.set('page', String(pagina))
  const consulta = parametros.toString()
  return requisitar<Pagina<ProjetoResumido>>(`/api/v1/projetos${consulta ? `?${consulta}` : ''}`)
}

export function listarAreas() {
  return requisitar<string[]>('/api/v1/projetos/areas')
}

/** Detalhe do projeto, ou `null` se não existe (404). */
export async function buscarProjeto(id: string): Promise<ProjetoDetalhado | null> {
  try {
    return await requisitar<ProjetoDetalhado>(`/api/v1/projetos/${encodeURIComponent(id)}`)
  } catch (erro) {
    if (ehErroDaApi(erro, 404)) return null
    throw erro
  }
}

/** Equipe com os e-mails, ou `null` para quem não participa (404). */
export async function buscarEquipe(id: string): Promise<MembroDaEquipe[] | null> {
  try {
    return await requisitar<MembroDaEquipe[]>(`/api/v1/projetos/${encodeURIComponent(id)}/equipe`)
  } catch (erro) {
    if (ehErroDaApi(erro, 404)) return null
    throw erro
  }
}

export function publicarProjeto(projeto: NovoProjeto) {
  return requisitar<{ id: string }>('/api/v1/projetos', { metodo: 'POST', corpo: projeto })
}

export function encerrarProjeto(id: string) {
  return requisitar(`/api/v1/projetos/${encodeURIComponent(id)}/encerramento`, { metodo: 'POST' })
}

export function listarMeusProjetos() {
  return requisitar<MeuProjeto[]>('/api/v1/me/projetos')
}

export function solicitarIngresso(id: string, mensagem: string) {
  return requisitar<Solicitacao>(`/api/v1/projetos/${encodeURIComponent(id)}/solicitacoes`, {
    metodo: 'POST',
    corpo: { mensagem },
  })
}

export function listarSolicitacoesRecebidas(id: string) {
  return requisitar<SolicitacaoRecebida[]>(`/api/v1/projetos/${encodeURIComponent(id)}/solicitacoes`)
}

export function listarMinhasSolicitacoes() {
  return requisitar<MinhaSolicitacao[]>('/api/v1/me/solicitacoes')
}

export function cancelarSolicitacao(id: string) {
  return requisitar(`/api/v1/solicitacoes/${encodeURIComponent(id)}`, { metodo: 'DELETE' })
}

export function aceitarSolicitacao(id: string) {
  return requisitar(`/api/v1/solicitacoes/${encodeURIComponent(id)}/aceite`, { metodo: 'POST' })
}

export function recusarSolicitacao(id: string) {
  return requisitar(`/api/v1/solicitacoes/${encodeURIComponent(id)}/recusa`, { metodo: 'POST' })
}

/** "2026-12-05" → "05/12/2026", sem passar por fuso horário. */
export function formatarData(data: string) {
  const [ano, mes, dia] = data.split('-')
  return `${dia}/${mes}/${ano}`
}

export type TipoOportunidade = 'PESQUISA'

export interface Sugestao {
  id: string
  tipo: TipoOportunidade
  titulo: string
  descricao: string
  vagas: number
  vagasRestantes: number
  inscricoesAte: string | null
  criadoEm: string
  /** Coeficiente de Jaccard em %, arredondado; 0 quando o perfil não tem competências. */
  percentual: number
  competencias: Competencia[]
  competenciasEmComum: Competencia[]
}

export interface Feed {
  /** Perfil sem competências: os itens vêm só por ordem de publicação. */
  semCompetencias: boolean
  itens: Sugestao[]
}

export function buscarFeed() {
  return requisitar<Feed>('/api/v1/feed')
}
