import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

const SENHA = 'uma frase longa e boa'

async function preencherEEnviar(senha: string, confirmacao = senha) {
  const usuario = userEvent.setup()
  await usuario.type(screen.getByLabelText('Nova senha'), senha)
  await usuario.type(screen.getByLabelText('Confirme a nova senha'), confirmacao)
  await usuario.click(screen.getByRole('button', { name: 'Ativar conta' }))
}

describe('ativação', () => {
  it('lê o token do fragmento e o remove da URL antes de qualquer envio', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    let fragmentoNoEnvio: string | null = null
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/ativacao': () => {
        fragmentoNoEnvio = window.location.hash
        return resposta(201, { mensagem: 'Conta ativada. Você já pode entrar com a senha que definiu.' })
      },
    })

    renderizarEm('/cadastro/ativar#token=token-do-email')

    // Assim que a tela aparece, o token já saiu da barra de endereço.
    expect(await screen.findByRole('heading', { name: 'Ativar conta' })).toBeTruthy()
    expect(window.location.hash).toBe('')
    expect(window.location.pathname).toBe('/cadastro/ativar')
    expect(chamadas).toHaveLength(0)

    await preencherEEnviar(SENHA)

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toContain('Conta ativada')
    const envio = chamadas.find((c) => c.url === '/api/v1/auth/ativacao')
    expect(envio?.corpo).toEqual({ token: 'token-do-email', senha: SENHA })
    expect(fragmentoNoEnvio).toBe('')
  })

  it('sem token no fragmento, mostra link inválido e não mostra o formulário', async () => {
    simularApi({})

    renderizarEm('/cadastro/ativar')

    expect((await screen.findByRole('alert')).textContent).toContain('Link de ativação inválido ou expirado')
    expect(screen.queryByLabelText('Nova senha')).toBeNull()
    expect(screen.getByRole('link', { name: 'Fazer novo cadastro' })).toBeTruthy()
  })

  it('422 mostra o motivo ligado ao campo e mantém o formulário', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'POST /api/v1/auth/ativacao': () =>
        resposta(422, { mensagem: 'Essa senha está entre as mais usadas e é fácil de adivinhar. Escolha outra.' }),
    })
    renderizarEm('/cadastro/ativar#token=t')

    await preencherEEnviar('senha comum demais')

    await screen.findByText(/entre as mais usadas/)
    const campo = screen.getByLabelText('Nova senha')
    expect(campo.getAttribute('aria-invalid')).toBe('true')
    const descricao = (campo.getAttribute('aria-describedby') ?? '')
      .split(' ')
      .map((id) => document.getElementById(id)?.textContent)
      .join(' ')
    expect(descricao).toContain('entre as mais usadas')
    expect(screen.getByRole('button', { name: 'Ativar conta' })).toBeTruthy()
  })

  it('400 mostra link inválido com atalho para novo cadastro', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'POST /api/v1/auth/ativacao': () => resposta(400, { mensagem: 'Link de ativação inválido ou expirado.' }),
    })
    renderizarEm('/cadastro/ativar#token=t')

    await preencherEEnviar(SENHA)

    expect((await screen.findByRole('alert')).textContent).toContain('inválido ou expirado')
    expect(screen.queryByLabelText('Nova senha')).toBeNull()
    expect(screen.getByRole('link', { name: 'Fazer novo cadastro' })).toBeTruthy()
  })

  it('senhas diferentes não chegam a ser enviadas', async () => {
    const chamadas = simularApi({})
    renderizarEm('/cadastro/ativar#token=t')

    await preencherEEnviar(SENHA, `${SENHA}!`)

    expect(await screen.findByText('As duas senhas não são iguais.')).toBeTruthy()
    expect(chamadas).toHaveLength(0)
  })
})
