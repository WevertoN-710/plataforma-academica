import { ehErroDaApi, requisitar } from './cliente'

export type NivelCurso = 'TECNICO_INTEGRADO' | 'TECNICO_SUBSEQUENTE' | 'SUPERIOR'

export interface Curso {
  id: string
  nome: string
  nivel: NivelCurso
  /** O nome com o nível entre parênteses, quando técnico. É o que a tela mostra. */
  nomeExibicao: string
}

export interface Competencia {
  id: string
  nome: string
  area: string
}

/** Resposta de GET e PUT em /me/perfil e de PUT /me/competencias. */
export interface MeuPerfil {
  usuarioId: string
  nomeExibicao: string
  curso: Curso | null
  periodo: string | null
  apresentacao: string | null
  competencias: Competencia[]
  atualizadoEm: string
}

/** Perfil de outra pessoa: sem matrícula nem e-mail. */
export interface PerfilPublico {
  usuarioId: string
  nomeExibicao: string
  curso: Curso | null
  apresentacao: string | null
  competencias: Competencia[]
}

export interface AreaDeCompetencias {
  area: string
  competencias: { id: string; nome: string }[]
}

export interface DadosDoPerfil {
  nomeExibicao: string
  cursoId: string | null
  periodo: string
  apresentacao: string
}

/** Limites conferidos também pela API. */
export const MAXIMO_DE_COMPETENCIAS = 15
export const APRESENTACAO_MAXIMA = 500
export const NOME_MAXIMO = 80
export const PERIODO_MAXIMO = 30

/** Perfil da própria conta, ou `null` enquanto ele não foi criado (404). */
export async function buscarMeuPerfil(): Promise<MeuPerfil | null> {
  try {
    return await requisitar<MeuPerfil>('/api/v1/me/perfil')
  } catch (erro) {
    if (ehErroDaApi(erro, 404)) return null
    throw erro
  }
}

export function salvarPerfil(dados: DadosDoPerfil) {
  return requisitar<MeuPerfil>('/api/v1/me/perfil', { metodo: 'PUT', corpo: dados })
}

export function definirCompetencias(ids: string[]) {
  return requisitar<MeuPerfil>('/api/v1/me/competencias', { metodo: 'PUT', corpo: { competencias: ids } })
}

/** Perfil de outra pessoa, ou `null` se não existe ou não está visível (404). */
export async function buscarPerfil(usuarioId: string): Promise<PerfilPublico | null> {
  try {
    return await requisitar<PerfilPublico>(`/api/v1/perfis/${encodeURIComponent(usuarioId)}`)
  } catch (erro) {
    if (ehErroDaApi(erro, 404)) return null
    throw erro
  }
}

export function listarCursos() {
  return requisitar<Curso[]>('/api/v1/cursos')
}

export function buscarCompetencias(busca: string) {
  return requisitar<AreaDeCompetencias[]>(`/api/v1/competencias?busca=${encodeURIComponent(busca)}`)
}

/** Tamanho em caracteres, como a API conta (um emoji vale um). */
export function tamanhoDoTexto(texto: string) {
  return [...texto].length
}
