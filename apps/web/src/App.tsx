import { Link, Route, Routes } from 'react-router-dom'
import { AreaLogada } from './autenticacao/AreaLogada'
import { Ativacao } from './autenticacao/Ativacao'
import { Cadastro } from './autenticacao/Cadastro'
import { Login } from './autenticacao/Login'
import { RecuperacaoSenha } from './autenticacao/RecuperacaoSenha'
import { EditarPerfil } from './perfil/EditarPerfil'
import { PerfilPublico } from './perfil/PerfilPublico'
import { DetalheDoProjeto } from './projetos/DetalheDoProjeto'
import { ListaDeProjetos } from './projetos/ListaDeProjetos'
import { MeusProjetos } from './projetos/MeusProjetos'
import { MinhasSolicitacoes } from './projetos/MinhasSolicitacoes'
import { PublicarProjeto } from './projetos/PublicarProjeto'
import { RotaProtegida } from './shared/sessao/RotaProtegida'
import { SoPara } from './shared/sessao/SoPara'
import { Layout } from './shared/ui/Layout'
import { useTitulo } from './shared/ui/titulo'

/** Rotas da aplicação, sem o roteador: os testes as montam com um roteador em memória. */
export function Rotas() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route
          index
          element={
            <RotaProtegida>
              <AreaLogada />
            </RotaProtegida>
          }
        />
        <Route
          path="perfil"
          element={
            <RotaProtegida>
              <EditarPerfil />
            </RotaProtegida>
          }
        />
        <Route
          path="perfis/:id"
          element={
            <RotaProtegida>
              <PerfilPublico />
            </RotaProtegida>
          }
        />
        <Route
          path="projetos"
          element={
            <RotaProtegida>
              <ListaDeProjetos />
            </RotaProtegida>
          }
        />
        <Route
          path="projetos/novo"
          element={
            <RotaProtegida>
              <SoPara tipo="SERVIDOR">
                <PublicarProjeto />
              </SoPara>
            </RotaProtegida>
          }
        />
        <Route
          path="projetos/:id"
          element={
            <RotaProtegida>
              <DetalheDoProjeto />
            </RotaProtegida>
          }
        />
        <Route
          path="meus-projetos"
          element={
            <RotaProtegida>
              <SoPara tipo="SERVIDOR">
                <MeusProjetos />
              </SoPara>
            </RotaProtegida>
          }
        />
        <Route
          path="minhas-solicitacoes"
          element={
            <RotaProtegida>
              <SoPara tipo="ALUNO">
                <MinhasSolicitacoes />
              </SoPara>
            </RotaProtegida>
          }
        />
        <Route path="entrar" element={<Login />} />
        <Route path="cadastro" element={<Cadastro />} />
        <Route path="cadastro/ativar" element={<Ativacao />} />
        <Route path="recuperar-senha" element={<RecuperacaoSenha />} />
        <Route path="*" element={<NaoEncontrada />} />
      </Route>
    </Routes>
  )
}

function NaoEncontrada() {
  useTitulo('Página não encontrada')
  return (
    <section className="cartao">
      <h1>Página não encontrada</h1>
      <p>O endereço não existe ou mudou.</p>
      <Link to="/">Ir para o início</Link>
    </section>
  )
}
