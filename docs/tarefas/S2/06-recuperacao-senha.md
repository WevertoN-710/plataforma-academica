# Tarefa 06 — Recuperação e alteração de senha

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-05, RF-NUC-06, RN-03, RNF-SEG-22
- **Depende de:** tarefa 05

## Objetivo

Quem esqueceu a senha recupera o acesso pelo e-mail institucional. Quem está logado troca
a senha informando a atual. Nos dois casos, as outras sessões são encerradas.

## Contexto e decisões já tomadas

- Tokens em `identidade.token_verificacao`, finalidade `RECUPERACAO`, guardados só como
  hash, uso único, validade de 30 minutos.
- Link com o token no fragmento, como no cadastro:
  `<url-base-web>/recuperar-senha#token=...`
- As regras de senha são as da tarefa 02, reaproveitadas.

## O que implementar

### Solicitar recuperação
`POST /api/v1/auth/recuperacao` — público, com CSRF.

Corpo: `{ "identificador": "..." }` (matrícula ou e-mail, como no login)
- Sempre **202** com mensagem genérica, exista ou não a conta, esteja ou não ativa.
- Só envia e-mail se a conta existir e estiver `ATIVA`.
- Ao emitir um token novo, invalidar os tokens de recuperação anteriores do mesmo usuário.
- Limites por identificador e por IP, com os mesmos cuidados do cadastro.
- E-mail enviado após o commit, de forma assíncrona.

### Confirmar recuperação
`POST /api/v1/auth/recuperacao/confirmacao` — público, com CSRF.

Corpo: `{ "token": "...", "novaSenha": "..." }`
- Token inexistente, expirado ou já usado: **400** com mensagem única
  `Link de recuperação inválido ou expirado.`
- Senha inválida: **422** com o motivo, sem consumir o token.
- Sucesso: gravar a nova senha, marcar `usado_em`, **encerrar todas as sessões** do
  usuário, responder **204**.

### Alterar senha estando logado
`PUT /api/v1/auth/senha` — autenticado, com CSRF.

Corpo: `{ "senhaAtual": "...", "novaSenha": "..." }`
- Senha atual incorreta: **400**, contando para o limite de tentativas do login
  (impede usar este endpoint para adivinhar a senha).
- Sucesso: gravar, encerrar as **outras** sessões, trocar o identificador da sessão atual,
  responder **204**.

### Aviso por e-mail
Após redefinição ou alteração, enviar e-mail curto informando que a senha foi alterada e
orientando a procurar a coordenação se não foi a pessoa. Sem link no e-mail.

### Auditoria
`RECUPERACAO_SOLICITADA` (só quando a conta existe; sem o identificador),
`SENHA_REDEFINIDA`, `SENHA_ALTERADA`, `SENHA_ALTERACAO_FALHA`.

## Testes obrigatórios

- Identificador existente e inexistente: respostas 202 idênticas; e-mail só no primeiro.
- Conta suspensa: 202 e nenhum e-mail.
- Segundo pedido invalida o token do primeiro.
- Confirmação com token válido: senha trocada, token marcado como usado, sessões encerradas.
- Token reutilizado, expirado e inexistente: 400 idêntico.
- Senha fraca na confirmação: 422 e o token continua válido.
- Alteração logada com senha atual errada: 400 e conta para o limite do login.
- Alteração logada correta: outras sessões encerradas, sessão atual mantida com novo
  identificador.
- URL do link vem da configuração mesmo com cabeçalho `Host` forjado.

## Verificação manual

Pedir recuperação, usar o link do Mailpit para trocar a senha, confirmar que a senha
antiga não entra mais e que a nova entra. Conferir o e-mail de aviso.

## Fora do escopo

Telas no frontend (S3). Alteração de e-mail.

## Critério de pronto

Testes passando e verificação manual com evidência.

**Mensagem de commit:** `Recuperacao e alteracao de senha (RF-NUC-05, RF-NUC-06)`
