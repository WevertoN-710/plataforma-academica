# Tarefas de desenvolvimento

Cada arquivo desta pasta é a especificação de uma fatia do sistema. As tarefas são
executadas pelo Claude Code, uma de cada vez, na ordem do índice, com revisão humana
entre elas.

## Protocolo de execução (para o Claude Code)

Ao receber "Execute docs/tarefas/<semana>/<arquivo>.md":

### Antes de começar
1. Leia o `CLAUDE.md` e a tarefa inteira antes de escrever qualquer código.
2. Confirme a branch indicada na tarefa e que o `git status` está limpo. Se não estiver,
   pare e informe.
3. Se a tarefa depender de outra ainda não concluída, pare e informe.

### Durante
4. Implemente apenas o que está em "O que implementar". Nada da seção "Fora do escopo".
5. Respeite as camadas e as regras do `CLAUDE.md`.
6. **Pare e pergunte** antes de seguir se encontrar algo que mude arquitetura, segurança,
   estrutura do banco já publicada, ou que contradiga a tarefa ou um ADR.
7. Decisões menores (nomes, organização interna, detalhes de implementação): decida e
   registre no relatório.
8. Nova dependência no `pom.xml` ou `package.json` só se a tarefa autorizar. Se precisar
   de outra, pare e pergunte.

### Ao terminar
9. Rode a suíte completa de testes (`./mvnw verify` em `apps/api`). Todos devem passar.
10. Faça a verificação manual indicada na tarefa, com a aplicação rodando, e mostre a
    evidência (status HTTP, e-mail no Mailpit, consulta ao banco).
11. Limpe os dados de teste criados no banco local e no Mailpit.
12. **Não faça commit.** Entregue o relatório e aguarde.
13. Só faça o commit quando receber exatamente: `Aprovado. Faça o commit.` Use a mensagem
    de commit indicada na tarefa. Sem `Co-Authored-By`. Não faça push, salvo se a tarefa
    pedir.

### Formato obrigatório do relatório

```
## Relatório — <número e nome da tarefa>

1. O que foi feito
2. Testes: quantidade nova, total da suíte e resultado
3. Verificação manual: o que foi testado e a evidência
4. Decisões que tomei (cada uma com o motivo)
5. Pontos que precisam de decisão sua (se nenhum, escreva "Nenhum")
6. Pendências para tarefas futuras (se nenhuma, escreva "Nenhuma")
```

## Índice — S2 (28/09 a 02/10) · branch `feature/identidade`

| Nº | Tarefa | Requisitos | Situação |
|---|---|---|---|
| 01 | Cadastro de aluno com envio de e-mail | RF-NUC-01 | Concluída |
| 02 | Ativação da conta | RF-NUC-01, RN-02 | Concluída |
| 03 | Cadastro de servidor | RF-NUC-02 | Concluída |
| 04 | Simplificação da arquitetura | ADR 0025 | Concluída |
| 05 | Auditoria básica | RF-NUC-17, RNF-SEG-11, 29 | Concluída |
| 06 | Login, sessão e logout | RF-NUC-03, 04 | Concluída |
| 07 | Recuperação e alteração de senha | RF-NUC-05, 06 | Concluída |
| 08 | Papéis, primeiro administrador e suspensão | RF-NUC-15 | Movida para a S3 |
| 09 | Integração contínua e pull request da S2 | RNF-SEG-13, 31 | Concluída |

**Prioridade se a semana apertar:** 04, 05 e 06 são indispensáveis. 07 e 08 podem passar
para a S3. A 09 fecha a semana com o que estiver pronto.

## Índice — S3 · tarefas vindas da S2

| Nº | Tarefa | Requisitos | Situação |
|---|---|---|---|
| 08 | Papéis, primeiro administrador e suspensão (`S2/08-papeis-admin.md`) | RF-NUC-15 | A fazer |

A especificação continua em `docs/tarefas/S2/`. A partir da S3, nenhum código entra na
`main` sem os jobs `api` e `web` do CI aprovados.

## Índice — SIEPEX

| Nº | Tarefa | Requisitos | Situação |
|---|---|---|---|
| 10 | Frontend: base e telas de autenticação (`SIEPEX/10-frontend-autenticacao.md`) | RF-NUC-01 a 06, RNF-SEG-07, 19, RNF-ACE-01 | Concluída |
| 11 | Perfil e competências (`SIEPEX/11-perfil-competencias.md`) | RF-NUC-08, 09, RN-16, 18, RNF-SEG-24, 37 | Concluída |
| 12 | Módulo I: projetos, solicitações, equipe e feed (`SIEPEX/12-modulo-pesquisa.md`) | RF-PES-01 a 08, RF-NUC-11, RN-04, 05, 06, 08, 09, 10, 15, 21, RNF-SEG-06, 30 | Concluída |
| 13 | Dados de demonstração, prints e roteiro do SIEPEX (`SIEPEX/13-demonstracao.md`) | — | Concluída |

## Pendências registradas (não fazer agora)

- Segundo fator (TOTP) para coordenação e administração: S3. **Obrigatório antes do piloto.**
- Aceite de termos de uso e aviso de privacidade: S3, junto com o perfil.
- Moderação (denúncias e suspensão por denúncia): lugar decidido no ADR 0025. Módulo do
  topo `moderacao`, que chama a API pública dos módulos que modera. Nasce quando for
  construído.
- Limite por IP atrás de proxy: ADR 0022, prazo S6.
- Separação dos usuários de banco (`app_migrador`, `app_runtime`): antes da publicação (S6).
- Limite de 5 solicitações pendentes (RN-06) sob concorrência: dois pedidos simultâneos
  do mesmo aluno para projetos diferentes podem deixá-lo com 6 pendentes. Risco aceito
  para o SIEPEX; proteger com bloqueio por aluno depois do SIEPEX.
- Recusar palavra comum seguida só de números ou símbolos (por exemplo, flamengo2019), com
  lista curta de bases. Depois do SIEPEX.
- Conferir, no cadastro de aluno, se os 3 dígitos do curso na matrícula existem no catálogo
  oficial de cursos (V7). Depois do SIEPEX.
