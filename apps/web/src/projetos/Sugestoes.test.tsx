import { screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

const ALUNO = { id: 'a1', tipoConta: 'ALUNO', papeis: [], matricula: '202499900001', perfilCompleto: true }
const SERVIDOR = { id: 's1', tipoConta: 'SERVIDOR', papeis: ['SERVIDOR'], email: 'lima@ifpa.edu.br', perfilCompleto: true }
const JAVA = { id: 'k1', nome: 'Java', area: 'Computação' }
const SQL = { id: 'k2', nome: 'Banco de dados', area: 'Computação' }
const PERFIL = { usuarioId: 'a1', nomeExibicao: 'Ana Souza', curso: null, competencias: [JAVA] }

function sugestao(id: string, titulo: string, percentual: number, emComum = [JAVA]) {
  return {
    id,
    tipo: 'PESQUISA',
    titulo,
    descricao: 'Descrição.',
    vagas: 2,
    vagasRestantes: 2,
    inscricoesAte: null,
    criadoEm: '2026-12-01T12:00:00Z',
    percentual,
    competencias: [JAVA, SQL],
    competenciasEmComum: emComum,
  }
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=x; path=/'
})

describe('sugestões para você', () => {
  it('mostra o percentual e as competências em comum, na ordem da API', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/me/perfil': () => resposta(200, PERFIL),
      'GET /api/v1/feed': () =>
        resposta(200, {
          semCompetencias: false,
          itens: [sugestao('p1', 'Monitoramento do lago', 72), sugestao('p2', 'Robótica', 40)],
        }),
    })
    renderizarEm('/')

    const bloco = await screen.findByRole('region', { name: 'Sugestões para você' })
    // Sugestões primeiro, como assunto da página; a conta é um cartão secundário.
    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('Sugestões para você')
    const conta = screen.getByRole('region', { name: 'Minha conta' })
    expect(within(conta).getByRole('heading', { level: 2, name: 'Minha conta' })).toBeTruthy()
    expect(bloco.compareDocumentPosition(conta) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
    const cartoes = await within(bloco).findAllByRole('listitem', { name: /Monitoramento|Robótica/ })
    expect(cartoes.map((cartao) => within(cartao).getByRole('link').textContent)).toEqual([
      'Monitoramento do lago',
      'Robótica',
    ])
    expect(within(cartoes[0]).getByText('72% compatível')).toBeTruthy()
    expect(within(cartoes[0]).getByRole('link').getAttribute('href')).toBe('/projetos/p1')
    const comuns = within(cartoes[0]).getByRole('list', { name: 'Competências em comum' })
    expect(within(comuns).getByText('Java')).toBeTruthy()
    expect(within(comuns).queryByText('Banco de dados')).toBeNull()
  })

  it('perfil sem competências recebe o convite e os projetos recentes, sem percentual', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/me/perfil': () => resposta(200, { ...PERFIL, competencias: [] }),
      'GET /api/v1/feed': () =>
        resposta(200, { semCompetencias: true, itens: [sugestao('p1', 'Monitoramento do lago', 0, [])] }),
    })
    renderizarEm('/')

    const bloco = await screen.findByRole('region', { name: 'Sugestões para você' })
    expect(await within(bloco).findByText(/Adicione suas competências ao perfil/)).toBeTruthy()
    expect(within(bloco).getByRole('link', { name: 'Completar perfil' }).getAttribute('href')).toBe('/perfil')
    expect(within(bloco).getByRole('link', { name: 'Monitoramento do lago' })).toBeTruthy()
    expect(within(bloco).queryByText(/compatível/)).toBeNull()
  })

  it('servidor não vê o bloco nem chama o feed', async () => {
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(200, SERVIDOR),
      'GET /api/v1/me/perfil': () => resposta(200, { ...PERFIL, usuarioId: 's1' }),
    })
    renderizarEm('/')

    expect(await screen.findByRole('heading', { level: 1, name: 'Minha conta' })).toBeTruthy()
    expect(screen.queryByRole('region', { name: 'Sugestões para você' })).toBeNull()
    expect(chamadas.some((chamada) => chamada.url === '/api/v1/feed')).toBe(false)
  })
})
