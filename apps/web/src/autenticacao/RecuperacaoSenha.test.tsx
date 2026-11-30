import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

const SENHA = 'uma frase longa e boa'

describe('recuperação de senha', () => {
  it('sem token, pede o identificador e mostra a mensagem genérica', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    const chamadas = simularApi({
      'POST /api/v1/auth/recuperacao': () =>
        resposta(202, { mensagem: 'Se houver uma conta ativa com esse identificador, enviaremos um link.' }),
    })
    renderizarEm('/recuperar-senha')

    const usuario = userEvent.setup()
    await usuario.type(screen.getByLabelText('Matrícula ou e-mail institucional'), '202438305309')
    await usuario.click(screen.getByRole('button', { name: 'Enviar link' }))

    expect((await screen.findByRole('status')).textContent).toContain('Se houver uma conta ativa')
    expect(chamadas[0].corpo).toEqual({ identificador: '202438305309' })
  })

  it('com token, remove o fragmento e redefine a senha', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(401),
      'POST /api/v1/auth/recuperacao/confirmacao': () => resposta(204),
    })
    renderizarEm('/recuperar-senha#token=token-de-recuperacao')

    expect(window.location.hash).toBe('')
    const usuario = userEvent.setup()
    await usuario.type(screen.getByLabelText('Nova senha'), SENHA)
    await usuario.type(screen.getByLabelText('Confirme a nova senha'), SENHA)
    await usuario.click(screen.getByRole('button', { name: 'Redefinir senha' }))

    expect((await screen.findByRole('status')).textContent).toContain('Senha redefinida')
    expect(chamadas.find((c) => c.metodo === 'POST')?.corpo).toEqual({
      token: 'token-de-recuperacao',
      novaSenha: SENHA,
    })
  })

  it('link aberto na mesma aba, com a tela já aberta, também lê e remove o token', async () => {
    simularApi({})
    renderizarEm('/recuperar-senha')
    expect(screen.getByRole('button', { name: 'Enviar link' })).toBeTruthy()

    // Só o fragmento muda: o navegador não recarrega a página.
    window.location.hash = '#token=chegou-depois'

    expect(await screen.findByRole('button', { name: 'Redefinir senha' })).toBeTruthy()
    await waitFor(() => expect(window.location.hash).toBe(''))
  })

  it('400 avisa que o link expirou e volta a oferecer o pedido de novo link', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    simularApi({
      'POST /api/v1/auth/recuperacao/confirmacao': () =>
        resposta(400, { mensagem: 'Link de recuperação inválido ou expirado.' }),
    })
    renderizarEm('/recuperar-senha#token=vencido')

    const usuario = userEvent.setup()
    await usuario.type(screen.getByLabelText('Nova senha'), SENHA)
    await usuario.type(screen.getByLabelText('Confirme a nova senha'), SENHA)
    await usuario.click(screen.getByRole('button', { name: 'Redefinir senha' }))

    expect((await screen.findByRole('alert')).textContent).toContain('inválido ou expirado')
    expect(screen.getByRole('button', { name: 'Enviar link' })).toBeTruthy()
  })
})
