# ADR 0023 — Persistência, normalização de identificadores e dependências entre camadas

- **Status:** Aceita
- **Data:** 2026-09-27
- **Módulo:** todos (primeira aplicação no módulo identidade)

## Contexto

A primeira fatia do módulo identidade (cadastro de aluno, RF-NUC-01) deixou três
questões resolvidas caso a caso, e cada uma precisa de um padrão para o resto do
sistema:

1. **JPA ou JDBC.** `cadastro_pendente` ganhou entidade JPA, mas a checagem de conta
   existente em `usuario` foi feita com `JdbcClient` (`ContasExistentes`). A escolha
   veio do escopo da fatia, não de um critério: mapear `Usuario` naquele momento
   exigiria decidir versão, enums e TOTP, que o cadastro não usava.
2. **Comparação sem diferenciar maiúsculas.** A primeira versão da V2 criava índices
   únicos sobre `lower(email)` e `lower(matricula)`. Consultas derivadas do Spring Data com
   `IgnoreCase` geram `upper(...)`, e consultas com igualdade simples não usam
   índices sobre `lower(...)`. Nos dois casos o banco deixaria de usar o índice.
3. **Camadas.** O caso de uso `CadastrarAluno` dependia direto dos repositórios e
   componentes de `infra`, mas o envio de e-mail passava por uma interface em
   `aplicacao`. Faltava uma regra dizendo quando usar cada forma.

## Decisão

### 1. JPA para o que o módulo escreve; `JdbcClient` só para leituras sem tabela correspondente

- Toda tabela que um módulo escreve é mapeada como entidade JPA, no pacote `dominio`
  do módulo dono do schema, com repositório Spring Data em `infra`.
- `JdbcClient` fica restrito a leituras que não correspondem a uma tabela:
  agregações, relatórios, projeções que juntam várias tabelas.
- Uma leitura simples de uma tabela que já tem entidade usa o repositório da entidade.

**Transição:** nada é refatorado agora. A regra se aplica a partir da fatia de ativação,
quando `Usuario` passa a ser entidade. Nessa fatia, `ContasExistentes` deixa de existir
e a checagem vira um método do repositório de `Usuario`.

### 2. Matrícula e e-mail normalizados em minúsculas no domínio; consultas por igualdade simples

- Matrícula e e-mail são convertidos para minúsculas no domínio (ex.: `Matricula`),
  antes de qualquer escrita **ou consulta**.
- Consultas usam igualdade simples sobre a coluna: sem `lower()`/`upper()` no SQL ou
  JPQL e sem `IgnoreCase` em métodos derivados do Spring Data.
- O banco garante a normalização com `CHECK (coluna = lower(coluna))`, e os índices
  (únicos ou não) são sobre a própria coluna. A V2 (`V2__identidade.sql`) já segue
  essa regra: a correção foi feita no próprio arquivo, que ainda não tinha sido publicado.
- A conversão usa `Locale.ROOT`, para não depender do idioma da máquina.

### 3. `aplicacao` depende direto dos repositórios do próprio módulo; interfaces só para efeitos externos

- Casos de uso em `aplicacao` podem injetar repositórios e componentes de `infra`
  **do próprio módulo** diretamente, sem interface intermediária.
- Uma interface em `aplicacao`, implementada em `infra`, fica reservada para efeitos
  que saem da aplicação: envio de e-mail, chamadas a serviços externos, filas.
  Exemplo: `EnvioDeEmailDeAtivacao` / `EnvioDeEmailDeAtivacaoSmtp`.
- Dependências entre módulos continuam sujeitas ao Spring Modulith (`ModulithTest`):
  um módulo nunca acessa `infra` de outro.

## Consequências

- Um só critério para escolher entre JPA e JDBC. Controle de concorrência (`@Version`)
  e ciclo de vida das entidades ficam com o JPA, onde há escrita.
- Os índices sobre `email` e `matricula` são usados por todas as consultas do código.
  Um valor fora do padrão é recusado pelo `CHECK` no banco.
- Qualquer entrada que chegue sem passar pelo domínio (scripts, cargas manuais) precisa
  converter para minúsculas antes, ou será recusada pelo `CHECK`.
- Menos interfaces sem propósito. Nos testes, os efeitos externos continuam fáceis de
  substituir (`@MockitoBean` na interface), e a persistência é testada contra o banco
  real (Testcontainers).
