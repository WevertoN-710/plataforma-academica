# Tarefa 02 — Ativação da conta

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-01 (conclusão), RN-02, RNF-SEG-02
- **Depende de:** tarefa 01 (cadastro de aluno)

## Objetivo

O aluno abre o link recebido por e-mail, define a senha e a conta passa a existir.
É a segunda metade do cadastro: só depois dela existe um registro em `identidade.usuario`.

## Contexto e decisões já tomadas

- O link tem o formato `http://localhost:5173/cadastro/ativar#token=...`. O frontend
  (S3) lê o fragmento e envia o token à API. Nesta tarefa, só a API.
- O token é guardado apenas como hash SHA-256 em `cadastro_pendente` e vale 30 minutos.
- ADR 0023: `Usuario` passa a ser entidade JPA nesta tarefa, e `ContasExistentes` deixa
  de existir, substituída por método do repositório com igualdade simples.
- A ativação **não** faz login automático. O usuário entra pela tela de login depois.
  Isso evita misturar criação de conta com criação de sessão.

## O que implementar

### Endpoint
`POST /api/v1/auth/ativacao` — público (declarar no `SecurityConfig`), com CSRF.

Corpo: `{ "token": "...", "senha": "..." }`

### Fluxo (uma transação)
1. Calcular o hash do token recebido e buscar o `cadastro_pendente` correspondente.
2. Se não existir ou estiver expirado: **400** com a mensagem
   `Link de ativação inválido ou expirado.` — a mesma para os dois casos.
3. Validar a senha (regras abaixo). Se inválida: **422** com o motivo, **sem consumir o
   token** (o usuário pode tentar outra senha com o mesmo link).
4. Se já existir usuário com a mesma matrícula ou e-mail (ativação concorrente ou link
   antigo): apagar o cadastro pendente e responder o mesmo 400 do passo 2.
5. Criar o `Usuario`: tipo `ALUNO`, status `ATIVA`, matrícula e e-mail normalizados,
   senha com Argon2id.
6. Apagar o cadastro pendente (o token deixa de existir: uso único).
7. Responder **201** sem dados sensíveis no corpo.

### Regras de senha (componente reutilizável, será usado nas tarefas 03 e 06)
- Mínimo de 12 e máximo de 128 caracteres.
- Sem regras de composição obrigatórias (maiúscula, símbolo etc.).
- Rejeitar senhas da lista de senhas comuns, com comparação sem diferenciar maiúsculas.
  A lista fica em `src/main/resources/seguranca/senhas-comuns.txt` e é carregada uma vez
  na inicialização. Use uma lista pública de senhas mais comuns com licença que permita
  redistribuição e registre a fonte e a licença no topo do arquivo.
- Rejeitar senha que contenha a matrícula.
- Mensagens de erro claras sobre qual regra falhou. Aqui não há risco de revelar
  informação: o usuário já provou a posse do e-mail ao ter o token.

### Hash de senha
- `Argon2PasswordEncoder` do Spring Security, com os parâmetros recomendados pela própria
  biblioteca para versões atuais.
- **Dependência autorizada:** `org.bouncycastle:bcprov-jdk18on`, exigida pelo Argon2 do
  Spring Security. Use a versão gerenciada pelo Spring Boot, se houver.
- O `PasswordEncoder` fica disponível como bean para as próximas tarefas.

### Entidade `Usuario`
- Mapeamento JPA de `identidade.usuario`, com `@Version` na coluna `versao`.
- Enums `TipoConta` e `StatusConta` gravados como texto.
- `UsuarioRepository` com a consulta de existência por matrícula ou e-mail,
  igualdade simples.
- Remover `ContasExistentes` e ajustar o cadastro de aluno para usar o repositório.

### Limpeza de cadastros expirados
- Tarefa agendada a cada hora apagando `cadastro_pendente` com `expira_em` no passado.

### Registro de decisão
- Criar `docs/adr/0024-uuid-v4.md`: identificadores gerados com `gen_random_uuid()`
  (versão 4), porque `uuidv7()` nativo só existe no PostgreSQL 18 e o projeto usa o 17;
  na escala do projeto a diferença de desempenho dos índices é irrelevante; reavaliar se
  o banco for atualizado.

## Testes obrigatórios

- Token válido e senha válida: conta criada, `senha_hash` começa com `$argon2id$`,
  cadastro pendente apagado, resposta 201.
- Token reutilizado após ativação: 400 com a mensagem genérica.
- Token expirado (use o `Clock` para simular): 400 com a mesma mensagem.
- Token inexistente: 400, resposta idêntica à do token expirado.
- Senha com 11 caracteres, senha da lista comum, senha contendo a matrícula: 422, e o
  mesmo token continua funcionando com uma senha válida em seguida.
- Usuário já existente com a mesma matrícula: 400 genérico e cadastro pendente apagado.
- A senha em claro não aparece em nenhuma coluna do banco.
- Tarefa de limpeza apaga apenas cadastros expirados.

## Verificação manual

1. Solicitar cadastro com a matrícula `202438305309`.
2. Copiar o token do link no Mailpit (`localhost:8025`).
3. Chamar `POST /api/v1/auth/ativacao` com o token e uma senha válida: esperar 201.
4. Consultar `identidade.usuario`: um registro `ALUNO`, `ATIVA`, com hash `$argon2id$`.
5. Repetir a mesma chamada: esperar 400.

## Fora do escopo

Login e sessão (tarefa 05). Tela de ativação no frontend (S3). Aceite de termos (S3).

## Critério de pronto

Todos os testes passando, verificação manual com evidência, `ContasExistentes` removida,
ADR 0024 criado.

**Mensagem de commit:** `Ativacao de conta com definicao de senha (RF-NUC-01)`
