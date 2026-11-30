// Único ponto de acesso à API. A sessão vive no cookie HttpOnly, que o navegador envia
// sozinho: este cliente nunca vê nem guarda token de sessão.

const COOKIE_CSRF = 'XSRF-TOKEN'
const CABECALHO_CSRF = 'X-XSRF-TOKEN'
const METODOS_QUE_ALTERAM = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

// Qualquer resposta da API emite o cookie de CSRF (modo SPA do Spring Security). Esta
// leitura não tem efeito colateral: sem sessão, responde 401 e não abre nenhuma.
const CAMINHO_QUE_EMITE_O_CSRF = '/api/v1/me'

const MENSAGENS_PADRAO: Record<number, string> = {
  0: 'Não foi possível falar com o servidor. Confira sua conexão e tente novamente.',
  401: 'É preciso entrar para continuar.',
  // Na prática, o cookie de CSRF não acompanhou o pedido.
  403: 'Não foi possível confirmar o pedido. Recarregue a página e tente novamente.',
  429: 'Muitas tentativas. Aguarde um pouco e tente novamente.',
}
const MENSAGEM_DE_ERRO_INTERNO = 'Erro interno. Tente novamente mais tarde.'
const MENSAGEM_GENERICA = 'Não foi possível atender ao pedido.'

type Metodo = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export class ErroDaApi extends Error {
  readonly status: number
  /** Segundos indicados em `Retry-After`, quando a API os informa (respostas 429). */
  readonly esperaEmSegundos: number | null

  constructor(status: number, mensagem: string, esperaEmSegundos: number | null = null) {
    super(mensagem)
    this.name = 'ErroDaApi'
    this.status = status
    this.esperaEmSegundos = esperaEmSegundos
  }
}

export function ehErroDaApi(erro: unknown, status?: number): erro is ErroDaApi {
  return erro instanceof ErroDaApi && (status === undefined || erro.status === status)
}

export async function requisitar<T = void>(
  caminho: string,
  opcoes: { metodo?: Metodo; corpo?: unknown } = {},
): Promise<T> {
  const metodo = opcoes.metodo ?? 'GET'
  const cabecalhos: Record<string, string> = { Accept: 'application/json' }
  if (opcoes.corpo !== undefined) {
    cabecalhos['Content-Type'] = 'application/json'
  }
  if (METODOS_QUE_ALTERAM.has(metodo)) {
    cabecalhos[CABECALHO_CSRF] = await obterTokenCsrf()
  }

  const resposta = await buscar(caminho, {
    method: metodo,
    credentials: 'same-origin',
    headers: cabecalhos,
    body: opcoes.corpo === undefined ? undefined : JSON.stringify(opcoes.corpo),
  })
  const corpo = await lerCorpo(resposta)
  if (!resposta.ok) {
    throw new ErroDaApi(resposta.status, mensagemDoErro(resposta.status, corpo), lerEspera(resposta))
  }
  return corpo as T
}

async function obterTokenCsrf(): Promise<string> {
  const existente = lerCookie(COOKIE_CSRF)
  if (existente) {
    return existente
  }
  await buscar(CAMINHO_QUE_EMITE_O_CSRF, { credentials: 'same-origin', headers: { Accept: 'application/json' } })
  const emitido = lerCookie(COOKIE_CSRF)
  if (!emitido) {
    throw new ErroDaApi(403, MENSAGENS_PADRAO[403])
  }
  return emitido
}

async function buscar(caminho: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(caminho, init)
  } catch {
    throw new ErroDaApi(0, MENSAGENS_PADRAO[0])
  }
}

function lerCookie(nome: string): string | null {
  for (const par of document.cookie.split(';')) {
    const [chave, ...valor] = par.trim().split('=')
    if (chave === nome) {
      return decodeURIComponent(valor.join('='))
    }
  }
  return null
}

async function lerCorpo(resposta: Response): Promise<unknown> {
  const tipo = resposta.headers.get('Content-Type') ?? ''
  if (resposta.status === 204 || !tipo.includes('json')) {
    return undefined
  }
  try {
    return await resposta.json()
  } catch {
    return undefined
  }
}

// A API responde em dois formatos: {"mensagem"} nos endpoints de identidade e Problem
// Details ({"detail"}) no login e nas respostas da segurança.
function mensagemDoErro(status: number, corpo: unknown): string {
  if (status === 403) {
    return MENSAGENS_PADRAO[403]
  }
  if (status >= 500) {
    return MENSAGEM_DE_ERRO_INTERNO
  }
  if (typeof corpo === 'object' && corpo !== null) {
    const { mensagem, detail } = corpo as { mensagem?: unknown; detail?: unknown }
    if (typeof mensagem === 'string' && mensagem) return mensagem
    if (typeof detail === 'string' && detail) return detail
  }
  return MENSAGENS_PADRAO[status] ?? MENSAGEM_GENERICA
}

function lerEspera(resposta: Response): number | null {
  const valor = resposta.headers.get('Retry-After')
  if (valor === null || !/^\d+$/.test(valor.trim())) {
    return null
  }
  return Number(valor.trim())
}

/** "45 segundos", "1 minuto", "3 minutos": sempre arredondado para cima. */
export function formatarEspera(segundos: number): string {
  if (segundos < 60) {
    return segundos === 1 ? '1 segundo' : `${segundos} segundos`
  }
  const minutos = Math.ceil(segundos / 60)
  return minutos === 1 ? '1 minuto' : `${minutos} minutos`
}
