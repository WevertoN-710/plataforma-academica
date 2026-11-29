# Tarefa 09 — Integração contínua e pull request da S2

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RNF-SEG-13, RNF-SEG-31, RNF-MAN-01
- **Depende de:** todas as tarefas da S2 que foram concluídas

## Objetivo

Criar o pipeline que roda a cada pull request e fechar a semana integrando a branch na
`main`. A partir daqui, nenhum código entra na `main` sem build e testes aprovados.

## O que implementar

### Workflow `.github/workflows/ci.yml`
Disparado em `pull_request` e em `push` para `main`. Dois jobs em paralelo:

**api**
- Java 21 (Temurin), com cache do Maven.
- `./mvnw -B verify` em `apps/api` (inclui os testes com Testcontainers, que funcionam
  nos executores Linux do GitHub).

**web**
- Node LTS, com cache do npm.
- `npm ci`, `npm run lint` e `npm run build` em `apps/web`.

### Permissão de execução do Maven Wrapper
No Windows, o `mvnw` costuma ser gravado no Git sem permissão de execução, e o CI falha no
Linux. Garantir a permissão:
`git update-index --chmod=+x apps/api/mvnw`

### Atualizar o índice de tarefas
Em `docs/tarefas/README.md`, marcar a situação real de cada tarefa da S2 e mover para a S3
as que não foram concluídas.

## Passos de integração

1. Commit do workflow, da permissão e do índice.
   **Mensagem:** `Integracao continua com build e testes (RNF-SEG-13)`
2. **Nesta tarefa o push está autorizado:** `git push -u origin feature/identidade`.
3. Informar o link para abrir o pull request e aguardar.

As etapas no site do GitHub (abrir o pull request, conferir o CI, exigir as verificações
na regra da branch e fazer o merge) são feitas pelo responsável, conforme o checklist.

## Critério de pronto

Pull request aberto com os dois jobs verdes, merge realizado, e a regra da `main` exigindo
as verificações do CI.
