import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { SeletorDeCompetencias } from '../perfil/SeletorDeCompetencias'
import { ehErroDaApi } from '../shared/api/cliente'
import { tamanhoDoTexto, type Competencia } from '../shared/api/perfil'
import {
  DESCRICAO_MAXIMA,
  listarAreas,
  MAXIMO_DE_COMPETENCIAS_DO_PROJETO,
  ORIENTADOR_MAXIMO,
  publicarProjeto,
  TITULO_MAXIMO,
  TITULO_MINIMO,
  VAGAS_MAXIMAS,
  type Modalidade,
} from '../shared/api/projetos'
import { AreaDeTexto } from '../shared/ui/AreaDeTexto'
import { Aviso } from '../shared/ui/Aviso'
import { CabecalhoDePagina } from '../shared/ui/CabecalhoDePagina'
import { Campo } from '../shared/ui/Campo'
import { Selecao } from '../shared/ui/Selecao'
import { useTitulo } from '../shared/ui/titulo'

type Erros = {
  titulo?: string
  descricao?: string
  modalidade?: string
  area?: string
  orientador?: string
  vagas?: string
  competencias?: string
}

/** Formulário de publicação (servidor). O prazo e o orientador são opcionais. */
export function PublicarProjeto() {
  useTitulo('Publicar projeto')
  const queryClient = useQueryClient()
  const navegar = useNavigate()
  const areas = useQuery({ queryKey: ['areas'], queryFn: listarAreas, staleTime: Infinity })
  const [titulo, setTitulo] = useState('')
  const [descricao, setDescricao] = useState('')
  const [modalidade, setModalidade] = useState<Modalidade | ''>('')
  const [area, setArea] = useState('')
  const [orientador, setOrientador] = useState('')
  const [vagas, setVagas] = useState('1')
  const [prazo, setPrazo] = useState('')
  const [competencias, setCompetencias] = useState<Competencia[]>([])
  const [erros, setErros] = useState<Erros>({})
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  const caracteresDaDescricao = tamanhoDoTexto(descricao.trim())

  function conferir(): Erros {
    const encontrados: Erros = {}
    const tamanhoDoTitulo = tamanhoDoTexto(titulo.trim())
    if (tamanhoDoTitulo < TITULO_MINIMO || tamanhoDoTitulo > TITULO_MAXIMO) {
      encontrados.titulo = `O título deve ter de ${TITULO_MINIMO} a ${TITULO_MAXIMO} caracteres.`
    }
    if (caracteresDaDescricao === 0) {
      encontrados.descricao = 'Informe a descrição.'
    } else if (caracteresDaDescricao > DESCRICAO_MAXIMA) {
      encontrados.descricao = `A descrição deve ter no máximo ${DESCRICAO_MAXIMA} caracteres.`
    }
    if (!modalidade) encontrados.modalidade = 'Escolha a modalidade.'
    if (!area) encontrados.area = 'Escolha a área.'
    const tamanhoDoOrientador = tamanhoDoTexto(orientador.trim())
    if (tamanhoDoOrientador === 1 || tamanhoDoOrientador > ORIENTADOR_MAXIMO) {
      encontrados.orientador = `O nome deve ter de 2 a ${ORIENTADOR_MAXIMO} caracteres.`
    }
    const numero = Number(vagas)
    if (!Number.isInteger(numero) || numero < 1 || numero > VAGAS_MAXIMAS) {
      encontrados.vagas = `Informe de 1 a ${VAGAS_MAXIMAS} vagas.`
    }
    if (competencias.length === 0) encontrados.competencias = 'Escolha ao menos uma competência.'
    return encontrados
  }

  async function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    setErro(null)
    const encontrados = conferir()
    setErros(encontrados)
    if (Object.keys(encontrados).length > 0 || !modalidade) return

    setEnviando(true)
    try {
      const { id } = await publicarProjeto({
        titulo,
        descricao,
        modalidade,
        area,
        orientadorNome: orientador,
        vagas: Number(vagas),
        inscricoesAte: prazo || null,
        competencias: competencias.map((competencia) => competencia.id),
      })
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['meus-projetos'] }),
        queryClient.invalidateQueries({ queryKey: ['projetos'] }),
      ])
      navegar(`/projetos/${id}`)
    } catch (falha) {
      setErro(ehErroDaApi(falha) ? falha.message : 'Não foi possível publicar o projeto.')
      setEnviando(false)
    }
  }

  return (
    <div className="pagina">
      <CabecalhoDePagina
        titulo="Publicar projeto"
        sobretitulo="Servidor"
        voltar={{ para: '/meus-projetos', texto: 'Meus projetos' }}
      >
        Os alunos com competências em comum vão ver o projeto nas sugestões, do mais ao menos compatível.
      </CabecalhoDePagina>
      <div className="pagina-corpo pagina-corpo-duas-colunas">
        <form className="folha" onSubmit={aoEnviar} noValidate>
          {erro && <Aviso tipo="erro">{erro}</Aviso>}
          <Campo rotulo="Título" required valor={titulo} aoMudar={setTitulo} erro={erros.titulo} />
          <AreaDeTexto
            rotulo="Descrição"
            required
            rows={6}
            valor={descricao}
            aoMudar={setDescricao}
            erro={erros.descricao}
            dica={
              <span className={caracteresDaDescricao > DESCRICAO_MAXIMA ? 'contador-excedido' : undefined}>
                {caracteresDaDescricao} de {DESCRICAO_MAXIMA} caracteres
              </span>
            }
          />
          <Selecao
            rotulo="Modalidade"
            required
            valor={modalidade}
            aoMudar={(valor) => setModalidade(valor as Modalidade | '')}
            erro={erros.modalidade}
          >
            <option value="">Escolha a modalidade</option>
            <option value="PESQUISA">Pesquisa</option>
            <option value="EXTENSAO">Extensão</option>
          </Selecao>
          <Selecao rotulo="Área" required valor={area} aoMudar={setArea} erro={erros.area}>
            <option value="">{areas.isPending ? 'Carregando…' : 'Escolha a área'}</option>
            {areas.data?.map((nome) => (
              <option key={nome} value={nome}>
                {nome}
              </option>
            ))}
          </Selecao>
          <Campo
            rotulo="Orientador ou orientadora (opcional)"
            valor={orientador}
            aoMudar={setOrientador}
            erro={erros.orientador}
            autoComplete="off"
          />
          <Campo
            rotulo="Vagas"
            type="number"
            inputMode="numeric"
            min={1}
            max={VAGAS_MAXIMAS}
            required
            valor={vagas}
            aoMudar={setVagas}
            erro={erros.vagas}
            dica="Quantos alunos podem entrar na equipe. Você não ocupa vaga."
          />
          <Campo
            rotulo="Inscrições até (opcional)"
            type="date"
            valor={prazo}
            aoMudar={setPrazo}
            dica="Último dia para os alunos solicitarem. Sem data, fica aberto até você encerrar."
          />
          <SeletorDeCompetencias
            rotulo="Competências exigidas"
            limite={MAXIMO_DE_COMPETENCIAS_DO_PROJETO}
            selecionadas={competencias}
            aoMudar={setCompetencias}
          />
          {erros.competencias && (
            <p className="campo-erro" role="alert">
              {erros.competencias}
            </p>
          )}
          <div className="acoes">
            <button type="submit" className="botao botao-principal" disabled={enviando}>
              {enviando ? 'Publicando…' : 'Publicar projeto'}
            </button>
            <Link to="/meus-projetos">Voltar para meus projetos</Link>
          </div>
        </form>
        <aside className="lateral" aria-label="Dicas">
          <section className="bloco-lateral bloco-lateral-areia" aria-labelledby="titulo-dicas">
            <h2 id="titulo-dicas">Para o projeto chegar a quem precisa</h2>
            <ol className="passos">
              <li>Escolha as competências que a equipe realmente vai usar. São elas que calculam a compatibilidade.</li>
              <li>Na descrição, diga o que os alunos vão fazer e quanto tempo por semana o projeto pede.</li>
              <li>Sem prazo, as inscrições ficam abertas até você encerrar na página do projeto.</li>
            </ol>
          </section>
        </aside>
      </div>
    </div>
  )
}
