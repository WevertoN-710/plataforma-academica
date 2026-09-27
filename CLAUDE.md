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

## Estrutura de módulos (pacotes em br.edu.ifpa.plataforma)
identidade, perfil, competencias, oportunidades, notificacoes, moderacao,
auditoria, metricas, cargahoraria, pesquisa, mentoria, compartilhado

Dentro de cada módulo: `web` (controllers e DTOs), `aplicacao` (casos de uso,
transações), `dominio` (entidades e regras), `infra` (repositórios).
O núcleo nunca depende dos módulos de domínio.

## Schemas do banco
identidade, nucleo, pesquisa, mentoria, cargahoraria, auditoria

## Ambiente local
`docker compose up -d` sobe PostgreSQL (5432) e Mailpit (1025 SMTP / 8025 web).

## Idioma
Código, nomes e comentários em português. Respostas em português.

## Tarefas
Toda tarefa em `docs/tarefas/` segue o protocolo de `docs/tarefas/README.md`: leitura
prévia, escopo, quando parar e perguntar, testes e verificação manual, e o formato
obrigatório do relatório. Não commitar ao terminar: entregar o relatório e só fazer o
commit ao receber exatamente `Aprovado. Faça o commit.`, com a mensagem indicada na tarefa.
