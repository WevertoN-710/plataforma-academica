import { describe, expect, it, vi } from 'vitest'
import { resposta, simularApi } from '../../test/utilitarios'
import { ErroDaApi, formatarEspera, requisitar } from './cliente'

describe('cliente HTTP', () => {
  it('envia X-XSRF-TOKEN igual ao cookie em POST', async () => {
    document.cookie = 'XSRF-TOKEN=valor-do-cookie; path=/'
    const chamadas = simularApi({ 'POST /api/v1/exemplo': () => resposta(204) })

    await requisitar('/api/v1/exemplo', { metodo: 'POST', corpo: { a: 1 } })

    expect(chamadas).toHaveLength(1)
    expect(chamadas[0].cabecalhos['X-XSRF-TOKEN']).toBe('valor-do-cookie')
  })

  it('não envia X-XSRF-TOKEN em GET', async () => {
    document.cookie = 'XSRF-TOKEN=valor-do-cookie; path=/'
    const chamadas = simularApi({ 'GET /api/v1/exemplo': () => resposta(200, { ok: true }) })

    const corpo = await requisitar<{ ok: boolean }>('/api/v1/exemplo')

    expect(corpo).toEqual({ ok: true })
    expect(chamadas[0].cabecalhos).not.toHaveProperty('X-XSRF-TOKEN')
  })

  it('sem o cookie, pede antes uma resposta que o emita e usa o valor emitido', async () => {
    const chamadas = simularApi({
      'GET /api/v1/me': () => {
        document.cookie = 'XSRF-TOKEN=emitido-agora; path=/'
        return resposta(401)
      },
      'POST /api/v1/exemplo': () => resposta(204),
    })

    await requisitar('/api/v1/exemplo', { metodo: 'POST' })

    expect(chamadas.map((c) => `${c.metodo} ${c.url}`)).toEqual([
      'GET /api/v1/me',
      'POST /api/v1/exemplo',
    ])
    expect(chamadas[1].cabecalhos['X-XSRF-TOKEN']).toBe('emitido-agora')
  })

  it('usa a mensagem dos dois formatos de erro da API', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'POST /api/v1/mensagem': () => resposta(422, { mensagem: 'Texto em mensagem.' }),
      'POST /api/v1/problema': () =>
        resposta(401, { type: 'about:blank', title: 'Unauthorized', status: 401, detail: 'Texto em detail.' }),
    })

    await expect(requisitar('/api/v1/mensagem', { metodo: 'POST' })).rejects.toMatchObject({
      status: 422,
      message: 'Texto em mensagem.',
    })
    await expect(requisitar('/api/v1/problema', { metodo: 'POST' })).rejects.toMatchObject({
      status: 401,
      message: 'Texto em detail.',
    })
  })

  it('expõe o Retry-After de uma resposta 429', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'POST /api/v1/exemplo': () => resposta(429, { detail: 'Muitas.' }, { 'Retry-After': '75' }),
    })

    const erro = await requisitar('/api/v1/exemplo', { metodo: 'POST' }).catch((e: unknown) => e)

    expect(erro).toBeInstanceOf(ErroDaApi)
    expect((erro as ErroDaApi).esperaEmSegundos).toBe(75)
  })

  it('falha de rede vira erro com status 0', async () => {
    vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')))

    await expect(requisitar('/api/v1/me')).rejects.toMatchObject({ status: 0 })
  })

  it('formata a espera arredondando para cima', () => {
    expect(formatarEspera(1)).toBe('1 segundo')
    expect(formatarEspera(45)).toBe('45 segundos')
    expect(formatarEspera(60)).toBe('1 minuto')
    expect(formatarEspera(61)).toBe('2 minutos')
  })
})
