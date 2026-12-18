import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderizarEm, resposta, simularApi } from '../test/utilitarios'

const ALUNO = { id: 'u1', tipoConta: 'ALUNO', papeis: [], matricula: '202499900001', perfilCompleto: true }
const BCC = {
  id: 'c1',
  nome: 'Bacharelado em Ciência da Computação',
  nivel: 'SUPERIOR',
  nomeExibicao: 'Bacharelado em Ciência da Computação',
}
const ELETRO_INTEGRADO = {
  id: 'c2',
  nome: 'Eletrotécnica',
  nivel: 'TECNICO_INTEGRADO',
  nomeExibicao: 'Eletrotécnica (Técnico Integrado)',
}
const ELETRO_SUBSEQUENTE = {
  id: 'c3',
  nome: 'Eletrotécnica',
  nivel: 'TECNICO_SUBSEQUENTE',
  nomeExibicao: 'Eletrotécnica (Técnico Subsequente)',
}

function competencia(indice: number) {
  return { id: `k${indice}`, nome: `Competência ${indice}`, area: 'Computação' }
}

function perfilCom(competencias: ReturnType<typeof competencia>[]) {
  return {
    usuarioId: 'u1',
    nomeExibicao: 'Ana Souza',
    curso: BCC,
    periodo: null,
    apresentacao: null,
    competencias,
    atualizadoEm: '2026-11-30T12:00:00Z',
  }
}

describe('edição do perfil', () => {
  it('o limite de 15 bloqueia a 16ª competência', async () => {
    const quinze = Array.from({ length: 15 }, (_, i) => competencia(i + 1))
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/me/perfil': () => resposta(200, perfilCom(quinze)),
      'GET /api/v1/cursos': () => resposta(200, [BCC]),
      'GET /api/v1/competencias?busca=java': () =>
        resposta(200, [{ area: 'Computação', competencias: [{ id: 'java', nome: 'Java' }] }]),
    })
    renderizarEm('/perfil')
    const usuario = userEvent.setup()

    expect(await screen.findByText('15 de 15')).toBeTruthy()
    await usuario.type(screen.getByRole('combobox', { name: 'Competências' }), 'java')
    await usuario.click(await screen.findByRole('option', { name: 'Java' }))

    expect((await screen.findByText(/Remova uma para escolher outra/)).textContent).toBe(
      'Você já escolheu 15 competências. Remova uma para escolher outra.',
    )
    expect(screen.getByText('15 de 15')).toBeTruthy()
    const escolhidas = screen.getByRole('list', { name: 'Competências escolhidas' })
    expect(within(escolhidas).getAllByRole('listitem')).toHaveLength(15)
    expect(within(escolhidas).queryByText('Java')).toBeNull()
  })

  it('remover uma etiqueta libera a escolha', async () => {
    const quinze = Array.from({ length: 15 }, (_, i) => competencia(i + 1))
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/me/perfil': () => resposta(200, perfilCom(quinze)),
      'GET /api/v1/cursos': () => resposta(200, [BCC]),
      'GET /api/v1/competencias?busca=java': () =>
        resposta(200, [{ area: 'Computação', competencias: [{ id: 'java', nome: 'Java' }] }]),
    })
    renderizarEm('/perfil')
    const usuario = userEvent.setup()

    await usuario.click(await screen.findByRole('button', { name: 'Remover Competência 1' }))
    expect(screen.getByText('14 de 15')).toBeTruthy()
    await usuario.type(screen.getByRole('combobox', { name: 'Competências' }), 'java')
    await usuario.click(await screen.findByRole('option', { name: 'Java' }))

    expect(screen.getByText('15 de 15')).toBeTruthy()
    expect(within(screen.getByRole('list', { name: 'Competências escolhidas' })).getByText('Java')).toBeTruthy()
  })

  it('cria o perfil e envia as competências escolhidas', async () => {
    document.cookie = 'XSRF-TOKEN=x; path=/'
    const java = { id: 'java', nome: 'Java', area: 'Computação' }
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(200, { ...ALUNO, perfilCompleto: false }),
      'GET /api/v1/me/perfil': () => resposta(404),
      'GET /api/v1/cursos': () => resposta(200, [BCC]),
      'GET /api/v1/competencias?busca=jav': () =>
        resposta(200, [{ area: 'Computação', competencias: [{ id: 'java', nome: 'Java' }] }]),
      'PUT /api/v1/me/perfil': () => resposta(200, perfilCom([])),
      'PUT /api/v1/me/competencias': () => resposta(200, perfilCom([java])),
    })
    renderizarEm('/perfil')
    const usuario = userEvent.setup()

    await usuario.type(await screen.findByLabelText('Nome de exibição'), 'Ana Souza')
    await waitFor(() => expect(screen.getByRole('option', { name: BCC.nome })).toBeTruthy())
    await usuario.selectOptions(screen.getByLabelText('Curso'), BCC.id)
    await usuario.type(screen.getByLabelText('Apresentação (opcional)'), '<b>oi</b>')
    expect(screen.getByText('9 de 500 caracteres')).toBeTruthy()
    const busca = screen.getByRole('combobox', { name: 'Competências' })
    await usuario.type(busca, 'jav')
    await screen.findByRole('option', { name: 'Java' })
    await usuario.keyboard('{ArrowDown}{Enter}')
    await usuario.click(screen.getByRole('button', { name: 'Salvar perfil' }))

    expect(await screen.findByText('Perfil salvo.')).toBeTruthy()
    const envios = chamadas.filter((chamada) => chamada.metodo === 'PUT')
    expect(envios.map((chamada) => chamada.url)).toEqual(['/api/v1/me/perfil', '/api/v1/me/competencias'])
    expect(envios[0].corpo).toEqual({
      nomeExibicao: 'Ana Souza',
      cursoId: BCC.id,
      periodo: '',
      apresentacao: '<b>oi</b>',
    })
    expect(envios[1].corpo).toEqual({ competencias: ['java'] })
  })

  it('separa os cursos por nível e diferencia as duas Eletrotécnicas', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, { ...ALUNO, perfilCompleto: false }),
      'GET /api/v1/me/perfil': () => resposta(404),
      'GET /api/v1/cursos': () => resposta(200, [BCC, ELETRO_INTEGRADO, ELETRO_SUBSEQUENTE]),
    })
    renderizarEm('/perfil')
    const usuario = userEvent.setup()

    const subsequente = await screen.findByRole('option', { name: 'Eletrotécnica (Técnico Subsequente)' })
    expect(subsequente.closest('optgroup')?.label).toBe('Técnico subsequente')
    const integrado = screen.getByRole('option', { name: 'Eletrotécnica (Técnico Integrado)' })
    expect(integrado.closest('optgroup')?.label).toBe('Técnico integrado')
    expect(screen.getByRole('option', { name: BCC.nome }).closest('optgroup')?.label).toBe('Superior')

    await usuario.selectOptions(screen.getByLabelText('Curso'), ELETRO_SUBSEQUENTE.id)
    expect((screen.getByLabelText('Curso') as HTMLSelectElement).selectedOptions[0].textContent).toBe(
      'Eletrotécnica (Técnico Subsequente)',
    )
  })

  it('aluno sem curso não envia', async () => {
    const chamadas = simularApi({
      'GET /api/v1/me': () => resposta(200, { ...ALUNO, perfilCompleto: false }),
      'GET /api/v1/me/perfil': () => resposta(404),
      'GET /api/v1/cursos': () => resposta(200, [BCC]),
    })
    renderizarEm('/perfil')
    const usuario = userEvent.setup()

    await usuario.type(await screen.findByLabelText('Nome de exibição'), 'Ana Souza')
    await usuario.click(screen.getByRole('button', { name: 'Salvar perfil' }))

    expect(await screen.findByText('Informe o seu curso.')).toBeTruthy()
    expect(chamadas.some((chamada) => chamada.metodo === 'PUT')).toBe(false)
  })
})

describe('perfil de outra pessoa', () => {
  it('mostra o texto da API como texto', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/perfis/u2': () =>
        resposta(200, {
          usuarioId: 'u2',
          nomeExibicao: 'Bia',
          curso: BCC,
          apresentacao: '<img src=x onerror=alert(1)>',
          competencias: [{ id: 'java', nome: 'Java', area: 'Computação' }],
        }),
    })
    renderizarEm('/perfis/u2')

    expect(await screen.findByRole('heading', { name: 'Bia' })).toBeTruthy()
    expect(screen.getByText('<img src=x onerror=alert(1)>')).toBeTruthy()
    expect(document.querySelector('img[src="x"]')).toBeNull()
    expect(screen.getByText('Java')).toBeTruthy()
  })

  it('mostra o curso técnico com o nível', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/perfis/u3': () =>
        resposta(200, {
          usuarioId: 'u3',
          nomeExibicao: 'Rui',
          curso: ELETRO_SUBSEQUENTE,
          apresentacao: null,
          competencias: [],
        }),
    })
    renderizarEm('/perfis/u3')

    expect(await screen.findByText('Eletrotécnica (Técnico Subsequente)')).toBeTruthy()
  })

  it('404 mostra perfil não encontrado', async () => {
    simularApi({
      'GET /api/v1/me': () => resposta(200, ALUNO),
      'GET /api/v1/perfis/u9': () => resposta(404),
    })
    renderizarEm('/perfis/u9')

    expect(await screen.findByRole('heading', { name: 'Perfil não encontrado' })).toBeTruthy()
  })
})
