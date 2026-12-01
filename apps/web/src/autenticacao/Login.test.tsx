import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

async function entrarCom(identificador: string, senha: string) {
  const usuario = userEvent.setup()
  await usuario.type(await screen.findByLabelText('Matrícula ou e-mail institucional'), identificador)
  await usuario.type(screen.getByLabelText('Senha'), senha)
  await usuario.click(screen.getByRole('button', { name: 'Entrar' }))
}

describe('login', () => {
  it('mostra quanto tempo esperar quando a API responde 429', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/login': () =>
        resposta(
          429,
          { type: 'about:blank', title: 'Too Many Requests', status: 429, detail: 'Muitas tentativas.' },
          { 'Retry-After': '120' },
        ),
    })
    renderizarEm('/entrar')

    await entrarCom('202438305309', 'qualquer senha')

    expect((await screen.findByRole('alert')).textContent).toBe(
      'Muitas tentativas. Aguarde 2 minutos e tente novamente.',
    )
  })

  it('401 mostra a mensagem genérica da API', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/login': () =>
        resposta(401, { status: 401, detail: 'Matrícula, e-mail ou senha incorretos.' }),
    })
    renderizarEm('/entrar')

    await entrarCom('202438305309', 'senha errada')

    expect((await screen.findByRole('alert')).textContent).toBe('Matrícula, e-mail ou senha incorretos.')
  })

  it('sucesso leva à área logada', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/login': () =>
        resposta(200, { id: '1', tipoConta: 'ALUNO', papeis: [], matricula: '202438305309', perfilCompleto: true }),
    })
    renderizarEm('/entrar')

    await entrarCom(' 202438305309 ', 'uma frase longa e boa')

    expect(await screen.findByRole('heading', { name: 'Minha conta' })).toBeTruthy()
    expect(screen.getByText('202438305309')).toBeTruthy()
    expect(chamadas.find((c) => c.metodo === 'POST')?.corpo).toEqual({
      identificador: '202438305309',
      senha: 'uma frase longa e boa',
    })
  })

  it('perfil incompleto leva a /perfil com o aviso', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/login': () =>
        resposta(200, { id: '1', tipoConta: 'ALUNO', papeis: [], matricula: '202438305309', perfilCompleto: false }),
      'GET /api/v1/me/perfil': () => resposta(404),
      'GET /api/v1/cursos': () => resposta(200, []),
    })
    renderizarEm('/entrar')

    await entrarCom('202438305309', 'uma frase longa e boa')

    expect(await screen.findByRole('heading', { name: 'Meu perfil' })).toBeTruthy()
    expect(window.location.pathname).toBe('/perfil')
    expect(await screen.findByText('Complete seu perfil para receber sugestões.')).toBeTruthy()
  })
})
