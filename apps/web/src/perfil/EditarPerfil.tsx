import { useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { ehErroDaApi } from '../shared/api/cliente'
import type { Conta } from '../shared/api/identidade'
import {
  APRESENTACAO_MAXIMA,
  definirCompetencias,
  NOME_MAXIMO,
  PERIODO_MAXIMO,
  salvarPerfil,
  tamanhoDoTexto,
  type Competencia,
  type MeuPerfil,
  type NivelCurso,
} from '../shared/api/perfil'
import { CHAVE_DA_CONTA, useConta } from '../shared/sessao/sessao'
import { AreaDeTexto } from '../shared/ui/AreaDeTexto'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Campo } from '../shared/ui/Campo'
import { Selecao } from '../shared/ui/Selecao'
import { useTitulo } from '../shared/ui/titulo'
import { CHAVE_DO_MEU_PERFIL, useCursos, useMeuPerfil } from './consultas'
import { SeletorDeCompetencias } from './SeletorDeCompetencias'

export function EditarPerfil() {
  useTitulo('Meu perfil')
  const { data: conta } = useConta()
  const perfil = useMeuPerfil()
  // Aviso deixado pelo login, quando o perfil ainda não existe.
  const aviso = (useLocation().state as { aviso?: string } | null)?.aviso

  // Só aparece dentro da RotaProtegida, que já garantiu a conta.
  if (!conta) return null
  const aluno = conta.tipoConta === 'ALUNO'
  return (
    <div className="pagina">
      <CabecalhoDePagina titulo="Meu perfil" sobretitulo={aluno ? 'Aluno' : 'Servidor'}>
        {aluno
          ? 'Seu nome, curso e competências. As competências decidem quais projetos aparecem nas suas sugestões.'
          : 'Seu nome, sua lotação e as competências da sua área, como os alunos vão ver.'}
      </CabecalhoDePagina>
      <div className={aluno ? 'pagina-corpo pagina-corpo-duas-colunas' : 'pagina-corpo'}>
        <div className="folha">
          {/* Só enquanto o perfil não existe: o estado da navegação sobrevive à recarga. */}
          {aviso && perfil.data === null && <Aviso tipo="info">{aviso}</Aviso>}
          {perfil.isPending && <p role="status">Carregando o perfil…</p>}
          {perfil.isError && <Aviso tipo="erro">{perfil.error.message}</Aviso>}
          {perfil.isSuccess && <FormularioDoPerfil conta={conta} inicial={perfil.data} />}
        </div>
        {aluno && (
          <aside className="lateral" aria-label="Sobre as competências">
            <section className="bloco-lateral bloco-lateral-areia" aria-labelledby="titulo-por-que">
              <h2 id="titulo-por-que">Por que as competências importam</h2>
              <p className="campo-dica">
                A compatibilidade com cada projeto é a parte das competências que vocês têm em comum. Escolha
                as que você já usou em aula, em estágio ou por conta própria.
              </p>
            </section>
          </aside>
        )}
      </div>
    </div>
  )
}

// Ordem dos grupos na seleção. O nome de cada opção já traz o nível quando é técnico, para
// que a seleção fechada diferencie as duas Eletrotécnicas.
const GRUPOS_DE_CURSO: { nivel: NivelCurso; rotulo: string }[] = [
  { nivel: 'SUPERIOR', rotulo: 'Superior' },
  { nivel: 'TECNICO_INTEGRADO', rotulo: 'Técnico integrado' },
  { nivel: 'TECNICO_SUBSEQUENTE', rotulo: 'Técnico subsequente' },
]

type Erros = { nome?: string; curso?: string; periodo?: string; apresentacao?: string }

function FormularioDoPerfil({ conta, inicial }: { conta: Conta; inicial: MeuPerfil | null }) {
  const queryClient = useQueryClient()
  const aluno = conta.tipoConta === 'ALUNO'
  const cursos = useCursos(aluno)
  const [nome, setNome] = useState(inicial?.nomeExibicao ?? '')
  const [cursoId, setCursoId] = useState(inicial?.curso?.id ?? '')
  const [periodo, setPeriodo] = useState(inicial?.periodo ?? '')
  const [apresentacao, setApresentacao] = useState(inicial?.apresentacao ?? '')
  const [competencias, setCompetencias] = useState<Competencia[]>(inicial?.competencias ?? [])
  const [erros, setErros] = useState<Erros>({})
  const [erro, setErro] = useState<string | null>(null)
  const [salvo, setSalvo] = useState(false)
  const [enviando, setEnviando] = useState(false)

  const caracteres = tamanhoDoTexto(apresentacao.trim())

  function conferir(): Erros {
    const encontrados: Erros = {}
    const tamanhoDoNome = tamanhoDoTexto(nome.trim())
    if (tamanhoDoNome < 2 || tamanhoDoNome > NOME_MAXIMO) {
      encontrados.nome = `O nome deve ter de 2 a ${NOME_MAXIMO} caracteres.`
    }
    if (aluno && !cursoId) {
      encontrados.curso = 'Informe o seu curso.'
    }
    if (tamanhoDoTexto(periodo.trim()) > PERIODO_MAXIMO) {
      encontrados.periodo = `O período deve ter no máximo ${PERIODO_MAXIMO} caracteres.`
    }
    if (caracteres > APRESENTACAO_MAXIMA) {
      encontrados.apresentacao = `A apresentação deve ter no máximo ${APRESENTACAO_MAXIMA} caracteres.`
    }
    return encontrados
  }

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErro(null)
    setSalvo(false)
    const encontrados = conferir()
    setErros(encontrados)
    if (Object.keys(encontrados).length > 0) return

    setEnviando(true)
    try {
      await salvarPerfil({ nomeExibicao: nome, cursoId: aluno ? cursoId : null, periodo, apresentacao })
      const atualizado = await definirCompetencias(competencias.map((competencia) => competencia.id))
      queryClient.setQueryData(CHAVE_DO_MEU_PERFIL, atualizado)
      // perfilCompleto mudou na conta.
      await queryClient.invalidateQueries({ queryKey: CHAVE_DA_CONTA })
      setSalvo(true)
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível salvar o perfil.')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={aoEnviar} noValidate>
      <Campo
        rotulo="Nome de exibição"
        autoComplete="name"
        required
        valor={nome}
        aoMudar={setNome}
        erro={erros.nome}
        dica="Como você quer ser chamado na plataforma."
      />
      {aluno && (
        <Selecao rotulo="Curso" required valor={cursoId} aoMudar={setCursoId} erro={erros.curso}>
          <option value="">{cursos.isPending ? 'Carregando…' : 'Escolha o seu curso'}</option>
          {GRUPOS_DE_CURSO.map(({ nivel, rotulo }) => (
            <optgroup key={nivel} label={rotulo}>
              {cursos.data
                ?.filter((curso) => curso.nivel === nivel)
                .map((curso) => (
                  <option key={curso.id} value={curso.id}>
                    {curso.nomeExibicao}
                  </option>
                ))}
            </optgroup>
          ))}
        </Selecao>
      )}
      <Campo
        rotulo="Período (opcional)"
        valor={periodo}
        aoMudar={setPeriodo}
        erro={erros.periodo}
        dica={aluno ? 'Por exemplo: 3º semestre.' : 'Por exemplo: Coordenação de Informática.'}
      />
      <AreaDeTexto
        rotulo="Apresentação (opcional)"
        rows={5}
        valor={apresentacao}
        aoMudar={setApresentacao}
        erro={erros.apresentacao}
        dica={
          <span className={caracteres > APRESENTACAO_MAXIMA ? 'contador-excedido' : undefined}>
            {caracteres} de {APRESENTACAO_MAXIMA} caracteres
          </span>
        }
      />
      <SeletorDeCompetencias selecionadas={competencias} aoMudar={setCompetencias} />
      {/* Perto do botão Salvar, onde a pessoa está olhando quando salva. */}
      {salvo && <Aviso tipo="sucesso">Perfil salvo.</Aviso>}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <div className="acoes">
        <button type="submit" className="botao botao-principal" disabled={enviando}>
          {enviando ? 'Salvando…' : 'Salvar perfil'}
        </button>
        {inicial && (
          <Link to={`/perfis/${inicial.usuarioId}`} className="botao botao-secundario">
            Ver como os outros veem
          </Link>
        )}
        <Link to="/">{aluno ? 'Voltar para o início' : 'Voltar para a minha conta'}</Link>
      </div>
    </form>
  )
}
