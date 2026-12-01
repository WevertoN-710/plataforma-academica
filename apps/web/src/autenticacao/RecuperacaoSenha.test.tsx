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
    expect(screen.getByText('Se pedir outro link, só o mais recente vai funcionar.')).toBeTruthy()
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

  describe('com o StrictMode, como em main.tsx', () => {
    async function redefinir() {
      const usuario = userEvent.setup()
      await usuario.type(await screen.findByLabelText('Nova senha'), SENHA)
      await usuario.type(screen.getByLabelText('Confirme a nova senha'), SENHA)
      await usuario.click(screen.getByRole('button', { name: 'Redefinir senha' }))
    }

    it('link aberto em aba nova lê o token uma vez e o envia', async () => {
      document.cookie = 'XSRF-TOKEN=x; path=/'
      const chamadas = simularApi({
        'GET /api/v1/me': () => resposta(401),
        'POST /api/v1/auth/recuperacao/confirmacao': () => resposta(204),
      })
      renderizarEm('/recuperar-senha#token=token-da-aba-nova', { strictMode: true })

      expect(window.location.hash).toBe('')
      await redefinir()

      expect((await screen.findByRole('status')).textContent).toContain('Senha redefinida')
      expect(chamadas.filter((c) => c.metodo === 'POST').map((c) => c.corpo)).toEqual([
        { token: 'token-da-aba-nova', novaSenha: SENHA },
      ])
    })

    it('link aberto na mesma aba que fez o pedido (só o fragmento muda) redefine a senha', async () => {
      document.cookie = 'XSRF-TOKEN=x; path=/'
      const chamadas = simularApi({
        'GET /api/v1/me': () => resposta(401),
        'POST /api/v1/auth/recuperacao': () => resposta(202, { mensagem: 'Se houver uma conta ativa…' }),
        'POST /api/v1/auth/recuperacao/confirmacao': () => resposta(204),
      })
      renderizarEm('/recuperar-senha', { strictMode: true })
      const usuario = userEvent.setup()
      await usuario.type(screen.getByLabelText('Matrícula ou e-mail institucional'), '202438305309')
      await usuario.click(screen.getByRole('button', { name: 'Enviar link' }))
      await screen.findByText(/O link vale por 30 minutos/)

      window.location.hash = '#token=token-da-mesma-aba'

      await redefinir()
      expect((await screen.findByRole('status')).textContent).toContain('Senha redefinida')
      expect(window.location.hash).toBe('')
      expect(chamadas.find((c) => c.url.endsWith('/confirmacao'))?.corpo).toEqual({
        token: 'token-da-mesma-aba',
        novaSenha: SENHA,
      })
    })

    it('um link mais novo aberto por cima do anterior substitui o token', async () => {
      document.cookie = 'XSRF-TOKEN=x; path=/'
      const chamadas = simularApi({
        'GET /api/v1/me': () => resposta(401),
        'POST /api/v1/auth/recuperacao/confirmacao': () => resposta(204),
      })
      renderizarEm('/recuperar-senha#token=link-anterior', { strictMode: true })
      await screen.findByLabelText('Nova senha')

      window.location.hash = '#token=link-mais-novo'
      await waitFor(() => expect(window.location.hash).toBe(''))

      await redefinir()
      await screen.findByRole('status')
      expect(chamadas.filter((c) => c.metodo === 'POST').map((c) => c.corpo)).toEqual([
        { token: 'link-mais-novo', novaSenha: SENHA },
      ])
    })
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
