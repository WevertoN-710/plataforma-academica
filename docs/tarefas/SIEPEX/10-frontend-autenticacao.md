# Tarefa 10 — Frontend: base e telas de autenticação

- **Semana:** SIEPEX (26 a 27/11) · **Branch:** `feature/frontend-autenticacao`, criada a partir da `main` depois do merge da tarefa 09
- **Requisitos:** RF-NUC-01 a 06 (lado do usuário), RNF-SEG-07, RNF-SEG-19, RNF-ACE-01
- **Depende de:** tarefas 06, 07 e 09

## Objetivo

Dar ao sistema as primeiras telas: cadastro, ativação, login, recuperação de senha e área
logada. Ao final, deve ser possível demonstrar no navegador o ciclo completo: cadastrar,
receber o e-mail no Mailpit, ativar, entrar e sair.

## Contexto e decisões já tomadas

- `apps/web` já existe (React, TypeScript, Vite) com proxy de `/api` para `localhost:8080`.
- `react-router-dom` e `@tanstack/react-query` já estão instalados.
- A sessão vive no cookie `HttpOnly`: o frontend nunca vê nem guarda token de sessão.
- O CSRF está em modo SPA: o backend emite o cookie `XSRF-TOKEN`, e toda requisição que
  altera estado precisa enviar o mesmo valor no cabeçalho `X-XSRF-TOKEN`.
- Os links dos e-mails apontam para `http://localhost:5173/cadastro/ativar#token=...` e
  `/recuperar-senha#token=...`. O token vem no **fragmento** da URL, que não é enviado ao
  servidor.
- O projeto será apresentado no II SIEPEX em 02/12. Prioridade: funcionar de ponta a
  ponta, ser legível no celular e no projetor, e não ter falhas de segurança no cliente.

## O que implementar

### Cliente HTTP (`src/shared/api`)
- Um único wrapper sobre `fetch`, com `credentials: 'same-origin'`.
- Em requisições `POST`, `PUT`, `PATCH` e `DELETE`, ler o cookie `XSRF-TOKEN` e enviar o
  cabeçalho `X-XSRF-TOKEN`. Se o cookie ainda não existir, fazer antes uma requisição que
  o emita.
  - **Backend, se necessário:** se não houver hoje um endpoint público que emita o cookie
    sem efeito colateral, crie `GET /api/v1/auth/csrf` respondendo 204, declarado como
    público no `SecurityConfig` e coberto por teste. Esta é a única alteração de backend
    autorizada nesta tarefa.
- Tratar respostas em Problem Details e no formato `{"mensagem"}` (ou só um, se a tarefa
  07 já tiver unificado), expondo ao componente um erro com `status` e mensagem amigável.
- `429`: expor o valor de `Retry-After` para a tela.

### Rotas e telas

| Rota | Tela | Comportamento |
|---|---|---|
| `/cadastro` | Cadastro | Duas abas: **Aluno** (matrícula) e **Servidor** (e-mail institucional). Sucesso mostra a mensagem genérica da API e orienta a verificar o e-mail. |
| `/cadastro/ativar` | Ativação | Lê o token do fragmento e **remove o fragmento da URL** com `history.replaceState` assim que o lê. Campos de senha e confirmação. Mostra as regras de senha antes do envio. 422 mostra o motivo e mantém o formulário; 400 mostra "link inválido ou expirado" com atalho para novo cadastro. Sucesso leva ao login. |
| `/entrar` | Login | Campo único "Matrícula ou e-mail institucional" e senha. 401 mostra a mensagem genérica; 429 mostra quanto tempo esperar. Sucesso leva a `/`. |
| `/recuperar-senha` | Recuperação | Sem token no fragmento: pede o identificador e mostra a mensagem genérica. Com token: remove o fragmento e pede a nova senha, com o mesmo tratamento da ativação. |
| `/` | Área logada | Protegida. Mostra os dados de `GET /me` (tipo de conta, matrícula ou e-mail, papéis), botão **Sair** e botão **Encerrar todas as sessões**. |

- **Rota protegida:** sem sessão (401 em `/me`), redireciona para `/entrar`.
- **Sair:** chama a API, limpa todo o cache do React Query e recarrega a página.
- **Layout:** cabeçalho com o nome "Rede Acadêmica Colaborativa" e área de conteúdo
  centralizada.
  - Visual limpo e institucional: verde como cor de destaque, fundo claro, boa legibilidade.
  - CSS próprio, sem biblioteca de componentes.
  - Funciona a partir de 360 px de largura.

### Regras de segurança no cliente
- Proibido `dangerouslySetInnerHTML`. Adicione uma regra de lint que falhe se aparecer.
- Nada de token, senha ou dado pessoal em `localStorage`, `sessionStorage` ou IndexedDB.
- Textos vindos da API sempre exibidos como texto.
- Os campos de senha usam `autocomplete="new-password"` na ativação e na recuperação, e
  `current-password` no login.

### Acessibilidade
- Todo campo com `<label>` associado.
- Erros ligados ao campo (`aria-describedby`) e anunciados (`aria-live`).
- Foco visível e navegação completa por teclado.
- Contraste mínimo de 4.5:1 no texto.

### Dependências autorizadas
- `vitest`, `@testing-library/react`, `@testing-library/user-event` e `jsdom`, apenas como
  dependências de desenvolvimento, para os testes abaixo.
- Nenhuma outra. Se precisar, pare e pergunte.

## Testes obrigatórios
- O cliente envia `X-XSRF-TOKEN` igual ao cookie em requisições `POST` e não envia em `GET`.
- A ativação lê o token do fragmento e o remove da URL antes de qualquer envio.
- A rota protegida redireciona para `/entrar` quando `/me` responde 401.
- O login mostra a mensagem de espera quando a API responde 429.
- `npm run lint` e `npm run build` passam sem erros.
- A suíte do backend continua passando, se o endpoint de CSRF tiver sido criado.

## Verificação manual
Com a API no perfil `dev`, o Docker de pé e `npm run dev`:
1. Cadastrar a matrícula `202438305309` pela tela e abrir o link recebido no Mailpit.
2. Conferir que, depois de carregada a tela de ativação, a barra de endereço **não**
   mostra mais o token.
3. Ativar, entrar, ver a área logada, sair e confirmar que `/` volta para `/entrar`.
4. Errar a senha seis vezes e ver a mensagem de espera.
5. Repetir o cadastro e o login com um e-mail de servidor.
6. Abrir as telas com largura de 360 px (DevTools) e conferir que nada quebra.
7. Tirar prints das telas de cadastro, ativação, login e área logada, em tamanho de
   celular e de desktop, e salvar em `docs/siepex/prints/`.
8. Limpar os dados de teste. A auditoria não permite apagar eventos: para não deixar lixo
   no banco local, prefira um banco descartável, como nas tarefas anteriores.

## Fora do escopo
- Perfil, competências e o módulo I (próximas tarefas).
- PWA e service worker.
- Telas de administração.
- Segundo fator (TOTP).

## Critério de pronto
Ciclo completo demonstrável no navegador, testes passando, lint e build limpos, prints
salvos.

**Mensagem de commit:** `Frontend: telas de cadastro, ativacao, login e area logada`
