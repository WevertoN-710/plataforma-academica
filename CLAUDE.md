# Plataforma — Rede Acadêmica Colaborativa (PI II, IFPA Tucuruí)

Monorepo: `apps/api` (Spring Boot 4, Java 21, Maven) e `apps/web` (React + TS + Vite).

## Regras invioláveis
- Toda mudança de estrutura do banco vem por migração Flyway. `ddl-auto` é `validate`.
- Migração ainda não enviada ao repositório remoto pode ser corrigida no próprio arquivo;
  migração já publicada nunca é alterada, só corrigida por uma nova.
- JPA para as tabelas que o módulo escreve; `JdbcClient` apenas para leituras que não
  correspondem a uma tabela (agregações, relatórios). (ADR 0023)
- Matrícula e e-mail são normalizados para minúsculas no domínio; consultas usam
  igualdade simples, sem `lower()` e sem `IgnoreCase`. (ADR 0023)
- `aplicacao` depende diretamente dos repositórios do próprio módulo; interfaces em
  `aplicacao` só para efeitos que saem da aplicação, como envio de e-mail. (ADR 0023)
- Autorização nega por padrão. Rotas públicas são declaradas uma a uma.
- Toda operação sobre um recurso verifica papel E propriedade.
- Recurso que o usuário não pode ver responde 404, nunca 403.
- DTOs próprios por operação. Entidades JPA nunca são expostas na API.
- Mensagens de erro genéricas; nada que revele se uma matrícula ou e-mail existe.
- Senhas com Argon2id. Tokens guardados só como hash, uso único, validade de 30 min.
- Sessão em cookie HttpOnly/Secure/SameSite. Nada de JWT no navegador.
- Fronteiras entre módulos verificadas pelo Spring Modulith (`ModulithTest`).
- Não incluir `Co-Authored-By` nos commits.

## Estrutura de módulos (pacotes em br.edu.ifpa.plataforma) — ADR 0025
- `identidade` — contas, cadastro, ativação, login, sessão, senhas, TOTP, papéis
- `perfil` — perfis, cursos, disciplinas e competências
- `oportunidades` — oportunidade genérica, solicitações, vínculos, mural e feed
- `pesquisa` — módulo I
- `mentoria` — módulo II, incluindo carga horária por enquanto
- `compartilhado` — segurança, tratamento de erros, auditoria e envio de notificações.
  Não depende de nenhum outro módulo.

**Módulos do topo:** funcionalidades que atravessam vários módulos ficam no topo:
dependem dos outros módulos, e nenhum módulo depende delas.
- `metricas` — somente leitura, consultas via `JdbcClient` (ADR 0023)
- `moderacao` — denúncias e suspensão por denúncia; chama a API pública dos módulos que
  modera. Não pode ficar em `compartilhado`, porque dependeria de `identidade`.
- `demonstracao` — carga de dados fictícios para apresentações, ativa só com os perfis
  `demo,dev`. Usa as classes `*DeDemonstracao` da API pública dos outros módulos, que
  também só existem com `demo` e `dev` ativos juntos, `@Profile("demo & dev")` (ADR 0025,
  seção 7).

Cada módulo nasce na tarefa que o usar; não criar pacotes vazios.

**Comunicação:** um módulo chama a API pública do outro diretamente, dentro da mesma
transação. A API pública são os tipos públicos no pacote raiz do módulo; os subpacotes
são internos. Sem registro persistente de eventos do Spring Modulith. Para agir depois
do commit (ex.: enviar e-mail), usar o próprio Spring (`TransactionSynchronization`,
`@TransactionalEventListener`).

**Camadas proporcionais:** módulos com regra de negócio têm `web` (controllers e DTOs),
`aplicacao` (casos de uso, transações), `dominio` (entidades e regras) e `infra`
(repositórios). Módulos simples podem ter só `web` e `aplicacao`.

## Schemas do banco
Schema não corresponde necessariamente a um módulo (ADR 0025):
- `identidade` — módulo `identidade`
- `nucleo` — módulos `perfil` e `oportunidades`
- `pesquisa` — módulo `pesquisa`
- `mentoria` e `cargahoraria` — módulo `mentoria`
- `auditoria` — módulo `compartilhado`

## Ambiente local
`docker compose up -d` sobe PostgreSQL (5433) e Mailpit (1025 SMTP / 8025 web).

## Idioma
Código, nomes e comentários em português. Respostas em português.

## Tarefas
Toda tarefa em `docs/tarefas/` segue o protocolo de `docs/tarefas/README.md`: leitura
prévia, escopo, quando parar e perguntar, testes e verificação manual, e o formato
obrigatório do relatório. Não commitar ao terminar: entregar o relatório e só fazer o
commit ao receber exatamente `Aprovado. Faça o commit.`, com a mensagem indicada na tarefa.

## Commits
- Adicionar os arquivos pelo nome (`git add caminho/do/arquivo`), conferindo o
  `git status` antes. Nunca usar `git add -A`, `git add .` nem `git commit -a`: eles
  levam junto arquivos gerados por acidente (ex.: `grep.exe.stackdump`).
- Não incluir `Co-Authored-By` nos commits.
