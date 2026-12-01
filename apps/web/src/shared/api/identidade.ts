import { ehErroDaApi, requisitar } from './cliente'

export type TipoConta = 'ALUNO' | 'SERVIDOR'
export type Papel = 'SERVIDOR' | 'COORDENACAO' | 'ADMIN'

/** Resposta de GET /me e do login. Aluno tem matrícula; servidor, e-mail. */
export interface Conta {
  id: string
  tipoConta: TipoConta
  papeis: Papel[]
  matricula?: string
  email?: string
  /** Falso enquanto a pessoa não criou o perfil. */
  perfilCompleto: boolean
}

interface Mensagem {
  mensagem: string
}

/** Conta da sessão atual, ou `null` se não houver sessão (401). */
export async function buscarConta(): Promise<Conta | null> {
  try {
    return await requisitar<Conta>('/api/v1/me')
  } catch (erro) {
    if (ehErroDaApi(erro, 401)) return null
    throw erro
  }
}

export function entrar(identificador: string, senha: string) {
  return requisitar<Conta>('/api/v1/auth/login', { metodo: 'POST', corpo: { identificador, senha } })
}

export function sair() {
  return requisitar('/api/v1/auth/logout', { metodo: 'POST' })
}

export function encerrarTodasAsSessoes() {
  return requisitar('/api/v1/auth/sessoes/encerramento', { metodo: 'POST' })
}

export function cadastrarAluno(matricula: string) {
  return requisitar<Mensagem>('/api/v1/auth/cadastro/aluno', { metodo: 'POST', corpo: { matricula } })
}

export function cadastrarServidor(email: string) {
  return requisitar<Mensagem>('/api/v1/auth/cadastro/servidor', { metodo: 'POST', corpo: { email } })
}

export function ativarConta(token: string, senha: string) {
  return requisitar<Mensagem>('/api/v1/auth/ativacao', { metodo: 'POST', corpo: { token, senha } })
}

export function solicitarRecuperacao(identificador: string) {
  return requisitar<Mensagem>('/api/v1/auth/recuperacao', { metodo: 'POST', corpo: { identificador } })
}

export function confirmarRecuperacao(token: string, novaSenha: string) {
  return requisitar('/api/v1/auth/recuperacao/confirmacao', { metodo: 'POST', corpo: { token, novaSenha } })
}
