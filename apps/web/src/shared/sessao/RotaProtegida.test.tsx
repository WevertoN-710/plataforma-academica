import { screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../../test/utilitarios'

describe('rota protegida', () => {
  it('redireciona para /entrar quando /me responde 401', async () => {
    simularApi({
      'GET /api/v1/me': () =>
        resposta(401, { type: 'about:blank', title: 'Unauthorized', status: 401, detail: 'É preciso entrar.' }),
    })

    renderizarEm('/')

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
    expect(window.location.pathname).toBe('/entrar')
  })

  it('com sessão, mostra os dados da conta', async () => {
    simularApi({
      'GET /api/v1/me': () =>
        resposta(200, { id: '1', tipoConta: 'SERVIDOR', papeis: ['SERVIDOR'], email: 'ana.souza@ifpa.edu.br' }),
    })

    renderizarEm('/')

    expect(await screen.findByRole('heading', { name: 'Minha conta' })).toBeTruthy()
    expect(screen.getByText('ana.souza@ifpa.edu.br')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Sair' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Encerrar todas as sessões' })).toBeTruthy()
  })
})
