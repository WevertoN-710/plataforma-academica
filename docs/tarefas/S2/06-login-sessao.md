# Tarefa 06 — Login, sessão e logout

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-03, RF-NUC-04, RN-03, RNF-SEG-03, 05, 21
- **Depende de:** tarefas 02, 03 e 05

## Objetivo

Permitir entrar e sair do sistema com sessão guardada no servidor e cookie seguro.
É a tarefa mais sensível da semana.

## Contexto e decisões já tomadas

- Sessão em cookie `HttpOnly`, guardada no PostgreSQL pelo Spring Session JDBC.
  Nada de JWT no navegador.
- CSRF já está ativo em modo SPA (`csrf().spa()`).
- Hoje o log mostra `Using generated security password`: o Spring Security criou um usuário
  padrão em memória porque não existe `UserDetailsService`. **Esta tarefa precisa eliminar
  esse usuário.** Ele não pode existir em nenhum ambiente publicado.

## O que implementar

### Endpoint de login
`POST /api/v1/auth/login` — público, com CSRF.

Corpo: `{ "identificador": "...", "senha": "..." }`
- Identificador só com dígitos: tratado como matrícula.
- Identificador com `@`: tratado como e-mail.
- Qualquer outro formato: mesma resposta de credencial incorreta.

### Autenticação
- `UserDetailsService` próprio, carregando o usuário pelo identificador normalizado.
- Usar o `AuthenticationManager` com o provedor padrão de usuário e senha e o
  `PasswordEncoder` Argon2 da tarefa 02.
- Só autentica usuário com status `ATIVA`.
- Autoridades: `ROLE_ALUNO` ou `ROLE_SERVIDOR` pelo tipo de conta, mais `ROLE_COORDENACAO`
  e `ROLE_ADMIN` a partir de `papel_usuario` não revogado.
- O nome do principal na sessão é o **id do usuário** (necessário para encerrar sessões).

### Respostas
- Sucesso: **200** com os dados de `/me` (abaixo).
- Qualquer falha — senha errada, usuário inexistente, conta pendente ou suspensa: **401**
  com a mensagem `Matrícula, e-mail ou senha incorretos.` Resposta idêntica em todos os casos.
- Desativar `formLogin`, `httpBasic` e o logout padrão. Erros de autenticação e acesso
  respondem em JSON (Problem Details), nunca com redirecionamento.

### Tempo de resposta uniforme (RNF-SEG-21)
O tempo não pode denunciar se a conta existe. Garanta que, para usuário inexistente, o
hash de senha também seja calculado (o provedor padrão do Spring Security faz isso;
confirme que nenhuma verificação anterior encurta o caminho).

### Limite de tentativas (RNF-SEG-05)
- Por identificador normalizado: após 5 falhas em 15 minutos, bloquear novas tentativas
  com atraso progressivo. O bloqueio vale para qualquer identificador, exista ou não a
  conta, para não revelar existência.
- Por IP: 20 falhas em 15 minutos.
- Bloqueado: **429** com cabeçalho `Retry-After`.
- O limite é verificado **antes** do cálculo do hash, para que o Argon2 não vire vetor de
  sobrecarga.
- Valores configuráveis.

### Sessão
- Trocar o identificador da sessão no login (proteção contra fixação de sessão).
- Cookie `HttpOnly`, `SameSite=Lax` e `Secure`.
- `Secure` é verdadeiro por padrão. Criar o perfil `dev` (`application-dev.yml`) que o
  desliga, porque o ambiente local usa HTTP. Nunca desligar fora do perfil `dev`.
- Expiração por inatividade de 60 minutos; 15 minutos para quem tem `COORDENACAO` ou
  `ADMIN`.
- Expiração absoluta de 12 horas desde o login, mesmo com atividade: gravar o horário do
  login na sessão e invalidar quando ultrapassar.
- Atualizar `ultimo_acesso_em` do usuário a cada login bem-sucedido.

### Outros endpoints
- `POST /api/v1/auth/logout` — autenticado: invalida a sessão atual, **204**.
- `POST /api/v1/auth/sessoes/encerramento` — autenticado: encerra todas as sessões do
  usuário, inclusive a atual, **204**.
- `GET /api/v1/me` — autenticado: `id`, `tipoConta`, `papeis`, `matricula` (aluno) ou
  `email` (servidor). Nada além disso.

### Auditoria
`LOGIN_SUCESSO`, `LOGIN_FALHA` (motivo nos detalhes: credencial ou bloqueio, sem o
identificador digitado), `LOGOUT`, `SESSOES_ENCERRADAS`.

## Testes obrigatórios

- Login com matrícula e com e-mail: 200 e cookie de sessão emitido.
- Senha errada, usuário inexistente, conta suspensa: 401 com resposta idêntica.
- O identificador da sessão muda após o login.
- Atributos do cookie: `HttpOnly`, `SameSite=Lax` e `Secure` fora do perfil `dev`.
- Sexta falha seguida para o mesmo identificador: 429 com `Retry-After`, inclusive para
  identificador inexistente.
- `/me` sem sessão: 401. Com sessão: dados corretos e nenhum campo extra.
- Logout invalida a sessão: `/me` passa a responder 401.
- Encerramento de sessões invalida uma segunda sessão aberta do mesmo usuário.
- Sessão com mais de 12 horas é invalidada mesmo com atividade (simular com `Clock`).
- **Não existe** `InMemoryUserDetailsManager` no contexto da aplicação.

## Verificação manual

1. Configurar o perfil `dev` para rodar localmente (ver checklist).
2. Subir a aplicação e confirmar que o log **não** mostra mais
   `Using generated security password`.
3. Ativar uma conta (tarefa 02), fazer login pelo PowerShell, chamar `/me`, fazer logout,
   chamar `/me` de novo e obter 401.
4. Errar a senha seis vezes e obter 429.

## Preparação para o TOTP (S3)

O segundo fator chega na S3, mas o login já deve nascer preparado para ele: isole a etapa
que cria a sessão autenticada, de modo que a S3 possa inserir um estado intermediário
("senha validada, segundo fator pendente") sem reescrever o fluxo. Não implemente o TOTP.

## Fora do escopo

Segundo fator TOTP (S3). Tela de login no frontend (S3). Recuperação de senha (tarefa 07).

## Critério de pronto

Testes passando, verificação manual com evidência, aviso de senha gerada ausente do log.

**Mensagem de commit:** `Login, sessao e logout com limite de tentativas (RF-NUC-03, RF-NUC-04)`
