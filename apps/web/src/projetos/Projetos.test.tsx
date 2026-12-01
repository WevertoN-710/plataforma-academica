import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

const ALUNO = { id: 'a1', tipoConta: 'ALUNO', papeis: [], matricula: '202499900001', perfilCompleto: true }
const SERVIDOR = { id: 's1', tipoConta: 'SERVIDOR', papeis: ['SERVIDOR'], email: 'lima@ifpa.edu.br', perfilCompleto: true }
const JAVA = { id: 'k1', nome: 'Java', area: 'Computação' }
const SQL = { id: 'k2', nome: 'Banco de dados', area: 'Computação' }

function projeto(alteracoes: Record<string, unknown> = {}) {
  return {
    id: 'p1',
    titulo: 'Monitoramento do lago',
    descricao: 'Coleta de dados da água.',
    modalidade: 'PESQUISA',
    area: 'Computação',
    orientadorNome: null,
    status: 'ABERTA',
    vagas: 1,
    vagasRestantes: 1,
    inscricoesAte: null,
    aceitaSolicitacoes: true,
    criadoEm: '2026-12-01T12:00:00Z',
    autor: { usuarioId: 's1', nomeExibicao: 'Prof. Carlos Lima' },
    competencias: [JAVA, SQL],
    competenciasEmComum: [JAVA],
    meuPapel: null,
    minhaSolicitacao: null,
    ...alteracoes,
  }
}

function recebida(status: string) {
  return {
    id: 'sol1',
    status,
    mensagem: 'Tenho interesse.',
    criadaEm: '2026-12-01T12:00:00Z',
    respondidaEm: null,
    solicitante: { usuarioId: 'a1', nomeExibicao: 'Ana Souza', curso: 'Bacharelado em Ciência da Computação', competencias: [JAVA] },
  }
}

const MEU_PROJETO = {
  id: 'p1',
  titulo: 'Monitoramento do lago',
  modalidade: 'PESQUISA',
  area: 'Computação',
  status: 'ABERTA',
  vagas: 1,
  vagasRestantes: 1,
  aceitaSolicitacoes: true,
  pendentes: 1,
  criadoEm: '2026-12-01T12:00:00Z',
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=x; path=/'
})

describe('navegação', () => {
  it('aluno vê projetos e as próprias solicitações', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/projetos': () => resposta(200, { itens: [], pagina: 0, totalDePaginas: 0 }),
      'GET /api/v1/projetos/areas': () => resposta(200, ['Computação']),
    })
    renderizarEm('/projetos')

    const navegacao = await screen.findByRole('navigation', { name: 'Principal' })
    const links = within(navegacao).getAllByRole('link').map((link) => link.textContent)
    expect(links).toEqual(['Projetos', 'Minhas solicitações', 'Perfil'])
    expect(within(navegacao).getByRole('button', { name: 'Sair' })).toBeTruthy()
  })

  it('servidor vê meus projetos e publicar projeto', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, SERVIDOR),
      'GET /api/v1/projetos': () => resposta(200, { itens: [], pagina: 0, totalDePaginas: 0 }),
      'GET /api/v1/projetos/areas': () => resposta(200, ['Computação']),
    })
    renderizarEm('/projetos')

    const navegacao = await screen.findByRole('navigation', { name: 'Principal' })
    const links = within(navegacao).getAllByRole('link').map((link) => link.textContent)
    expect(links).toEqual(['Projetos', 'Meus projetos', 'Publicar projeto', 'Perfil'])
  })

  it('aluno não abre a publicação de projeto', async () => {
    simularApi({ 'GET /api/v1/me': () => resposta(200, ALUNO) })
    renderizarEm('/projetos/novo')

    expect(await screen.findByRole('heading', { name: 'Página não encontrada' })).toBeTruthy()
  })

  it('sem sessão, não há navegação', async () => {
    simularApi({ 'GET /api/v1/me': () => resposta(401) })
    renderizarEm('/entrar')

    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeTruthy()
    expect(screen.queryByRole('navigation', { name: 'Principal' })).toBeNull()
  })
})

describe('detalhe do projeto', () => {
  it('o botão de solicitar some depois de solicitar', async () => {
    let solicitou = false
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/projetos/p1': () =>
        resposta(
          200,
          projeto(
            solicitou
              ? { minhaSolicitacao: { id: 'sol1', status: 'PENDENTE', mensagem: 'Oi', criadaEm: '2026-12-01T12:00:00Z', respondidaEm: null } }
              : {},
          ),
        ),
      'POST /api/v1/projetos/p1/solicitacoes': () => {
        solicitou = true
        return resposta(201, { id: 'sol1', status: 'PENDENTE', mensagem: 'Oi', criadaEm: '2026-12-01T12:00:00Z', respondidaEm: null })
      },
    })
    renderizarEm('/projetos/p1')
    const usuario = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Monitoramento do lago' })).toBeTruthy()
    expect(screen.getByText('Você tem 1 de 2 competências exigidas.')).toBeTruthy()
    expect(screen.getByText('(você tem)', { exact: false }).closest('li')?.textContent).toContain('Java')
    await usuario.type(screen.getByLabelText('Mensagem para o responsável (opcional)'), 'Oi')
    await usuario.click(screen.getByRole('button', { name: 'Solicitar ingresso' }))

    expect(await screen.findByText(/Solicitação enviada/)).toBeTruthy()
    expect(screen.getByText('Pendente')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Solicitar ingresso' })).toBeNull()
    expect(chamadas.find((chamada) => chamada.metodo === 'POST')?.corpo).toEqual({ mensagem: 'Oi' })
  })

  it('participante vê a equipe com os e-mails', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/projetos/p1': () => resposta(200, projeto({ meuPapel: 'MEMBRO' })),
      'GET /api/v1/projetos/p1/equipe': () =>
        resposta(200, [
          { usuarioId: 's1', nomeExibicao: 'Prof. Carlos Lima', papel: 'AUTOR', email: 'lima@ifpa.edu.br' },
          { usuarioId: 'a1', nomeExibicao: 'Ana Souza', papel: 'MEMBRO', email: '202499900001@aluno.ifpa.edu.br' },
        ]),
    })
    renderizarEm('/projetos/p1')

    const equipe = await screen.findByRole('list', { name: 'Equipe' })
    expect(within(equipe).getByRole('link', { name: 'lima@ifpa.edu.br' }).getAttribute('href')).toBe(
      'mailto:lima@ifpa.edu.br',
    )
    expect(screen.queryByRole('button', { name: 'Solicitar ingresso' })).toBeNull()
  })
})

describe('meus projetos', () => {
  it('aceitar atualiza a lista', async () => {
    let aceitou = false
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(200, SERVIDOR),
      'GET /api/v1/me/projetos': () =>
        resposta(200, [aceitou ? { ...MEU_PROJETO, pendentes: 0, vagasRestantes: 0 } : MEU_PROJETO]),
      'GET /api/v1/projetos/p1/solicitacoes': () => resposta(200, [recebida(aceitou ? 'ACEITA' : 'PENDENTE')]),
      'POST /api/v1/solicitacoes/sol1/aceite': () => {
        aceitou = true
        return resposta(204)
      },
    })
    renderizarEm('/meus-projetos')
    const usuario = userEvent.setup()

    expect(await screen.findByText('Ana Souza')).toBeTruthy()
    expect(screen.getByText('Solicitações pendentes (1)')).toBeTruthy()
    expect(screen.getByText('Tenho interesse.')).toBeTruthy()
    await usuario.click(screen.getByRole('button', { name: 'Aceitar Ana Souza' }))

    expect(await screen.findByText('Nenhuma solicitação pendente.')).toBeTruthy()
    expect(screen.getByText('Solicitações pendentes (0)')).toBeTruthy()
    expect(screen.getByText('Sem vagas restantes')).toBeTruthy()
    expect(chamadas.some((chamada) => chamada.metodo === 'POST' && chamada.url === '/api/v1/solicitacoes/sol1/aceite')).toBe(
      true,
    )
  })

  it('aceite sem vaga mostra a mensagem da API', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, SERVIDOR),
      'GET /api/v1/me/projetos': () => resposta(200, [MEU_PROJETO]),
      'GET /api/v1/projetos/p1/solicitacoes': () => resposta(200, [recebida('PENDENTE')]),
      'POST /api/v1/solicitacoes/sol1/aceite': () =>
        resposta(
          409,
          { status: 409, detail: 'Não há vagas restantes. A solicitação continua pendente.' },
          { 'Content-Type': 'application/problem+json' },
        ),
    })
    renderizarEm('/meus-projetos')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Aceitar Ana Souza' }))

    expect(await screen.findByText('Não há vagas restantes. A solicitação continua pendente.')).toBeTruthy()
    await waitFor(() =>
      expect((screen.getByRole('button', { name: 'Aceitar Ana Souza' }) as HTMLButtonElement).disabled).toBe(false),
    )
  })
})

describe('minhas solicitações', () => {
  it('cancelar uma pendente', async () => {
    let cancelou = false
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/me/solicitacoes': () =>
        resposta(200, [
          {
            id: 'sol1',
            status: cancelou ? 'CANCELADA' : 'PENDENTE',
            mensagem: null,
            criadaEm: '2026-12-01T12:00:00Z',
            respondidaEm: null,
            oportunidade: { id: 'p1', titulo: 'Monitoramento do lago' },
          },
        ]),
      'DELETE /api/v1/solicitacoes/sol1': () => {
        cancelou = true
        return resposta(204)
      },
    })
    renderizarEm('/minhas-solicitacoes')
    const usuario = userEvent.setup()

    await usuario.click(
      await screen.findByRole('button', { name: 'Cancelar a solicitação para Monitoramento do lago' }),
    )

    expect(await screen.findByText('Cancelada')).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Cancelar a solicitação/ })).toBeNull()
  })
})
