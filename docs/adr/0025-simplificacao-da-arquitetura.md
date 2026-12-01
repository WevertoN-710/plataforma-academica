# ADR 0025 — Simplificação da arquitetura: seis módulos e sem eventos persistentes

- **Status:** Aceita
- **Data:** 2026-09-27
- **Módulo:** todos

## Contexto

A arquitetura foi desenhada com muitos módulos (identidade, perfil, competências,
oportunidades, notificações, moderação, auditoria, métricas, carga horária, pesquisa,
mentoria e compartilhado), comunicação por eventos com registro persistente do Spring
Modulith e as quatro camadas (`web`, `aplicacao`, `dominio`, `infra`) em todo módulo.

O projeto é tocado por uma equipe pequena, com poucas horas por semana, para algumas
centenas de usuários. Cada módulo, evento e camada a mais custa tempo de construção e de
manutenção, e boa parte desse custo protegia a arquitetura contra um crescimento que
não está previsto.

O registro persistente de eventos também deixava uma pendência: a tabela
`event_publication` era criada pela biblioteca (`jdbc-schema-initialization`), fora das
migrações Flyway, o que contraria a regra de que toda estrutura do banco vem por migração.

A régua desta decisão: **complexidade que protege pessoas fica; complexidade que protege
a arquitetura contra um futuro hipotético sai.**

## Decisão

### 1. Seis módulos

| Módulo | Conteúdo |
|---|---|
| `identidade` | contas, cadastro, ativação, login, sessão, senhas, TOTP, papéis |
| `perfil` | perfis, cursos, disciplinas e competências |
| `oportunidades` | oportunidade genérica, solicitações, vínculos, mural e feed |
| `pesquisa` | módulo I |
| `mentoria` | módulo II, incluindo carga horária por enquanto |
| `compartilhado` | segurança, tratamento de erros, auditoria e envio de notificações |

- `compartilhado` **não pode depender de nenhum outro módulo**. Os demais podem depender
  dele.
- Moderação e métricas não entram nesta lista: são módulos do topo (item 4).
- Cada módulo nasce na tarefa que o usar; não se criam pacotes vazios.

### 2. Comunicação por chamada direta, sem registro persistente de eventos

- Um módulo usa outro chamando a API pública dele, de forma síncrona e dentro da mesma
  transação.
- A API pública de um módulo são os tipos públicos no pacote raiz do módulo (por exemplo,
  `br.edu.ifpa.plataforma.identidade`). Os subpacotes (`web`, `aplicacao`, `dominio`,
  `infra`) são internos: o Spring Modulith recusa o acesso a eles vindo de outro módulo.
- O registro persistente de eventos do Spring Modulith (`spring-modulith-starter-jdbc`,
  tabela `event_publication`) sai, assim como os componentes de execução, observabilidade
  e Actuator do Modulith. Fica apenas o `spring-modulith-starter-test`, usado pelo
  `ModulithTest`.
- Os mecanismos do próprio Spring continuam permitidos: `TransactionSynchronization` ou
  `@TransactionalEventListener` para agir depois do commit (por exemplo, enviar e-mail).

### 3. Camadas proporcionais

- Módulos com regra de negócio mantêm `web`, `aplicacao`, `dominio` e `infra`.
- Módulos simples podem ter só `web` e `aplicacao`.

### 4. Módulos do topo

Funcionalidades que atravessam vários módulos ficam no topo da arquitetura: **dependem dos
outros módulos, e nenhum módulo depende delas.** Assim, elas enxergam tudo o que precisam
sem criar ciclos e sem puxar dependências para dentro de `compartilhado`.

- `metricas`: somente leitura. Consultas por `JdbcClient`, por serem agregações que não
  correspondem a uma tabela (ADR 0023). Não escreve em nenhuma tabela.
- `moderacao` (denúncias e suspensão por denúncia): chama a API pública dos módulos que
  modera, como `identidade` para suspender uma conta. Não pode ficar em `compartilhado`,
  porque precisaria depender de `identidade` e criaria um ciclo.
- Os dois nascem apenas quando forem construídos.

### 5. Inversão de dependência para consultas de baixo para cima

Quando um módulo de baixo precisar de uma informação que pertence a um módulo de cima,
ele **declara uma interface no próprio pacote raiz** (sua API pública), e o módulo de cima
a implementa. Assim a dependência continua indo só de cima para baixo e não surge ciclo.

- Exemplo (tarefa 11): o `GET /me`, em `identidade`, informa se o perfil está completo.
  `identidade` declara `CompletudeDoPerfil` no pacote raiz; `perfil` a implementa
  (`CompletudeDoPerfilPorCadastro`). `perfil` depende de `identidade`, e `identidade`
  continua dependendo só de `compartilhado`.
- A interface expõe só o necessário (um booleano, um resumo), nunca entidades.
- O `ModulithTest` continua conferindo que não há ciclos.

### 6. Dados de contato na API pública

`identidade` expõe `Contas.emailInstitucional(usuarioId)` (tarefa 12a) para que a equipe
de uma oportunidade veja o e-mail dos colegas (RN-15). Como qualquer módulo de cima pode
chamar a API pública, a regra fica explícita:

- O método **só pode ser usado depois de verificar que quem pede tem direito ao contato**.
  Hoje o único uso é a consulta de equipe (`ConsultarEquipe`, em `oportunidades`), que
  responde 404 a quem não participa da oportunidade antes de buscar qualquer e-mail.
- **Qualquer novo uso exige revisão** antes de entrar no código.
- O mesmo vale para qualquer outro dado de contato que venha a ser exposto.

### 7. Carga de demonstração (tarefa 13)

O módulo do topo `demonstracao` cria os dados fictícios das apresentações. Ele precisa
criar contas já ativas (sem o e-mail de ativação), perfis, projetos e solicitações, mas a
API pública dos módulos de baixo é quase toda de leitura. A regra:

- Cada módulo de baixo expõe, no pacote raiz, uma classe `*DeDemonstracao`
  (`ContasDeDemonstracao`, `PerfisDeDemonstracao`, `ProjetosDeDemonstracao`) anotada com
  `@Profile("demo & dev")`. **Sem os dois perfis ativos juntos, o bean não existe**, e nenhum outro módulo
  consegue criar contas por esse caminho.
- Essas classes passam pelos mesmos casos de uso e regras da aplicação: formato de
  matrícula e e-mail, política de senha, o mesmo `PasswordEncoder`, limites do perfil e do
  projeto, auditoria. Nada de SQL com hash copiado.
- A carga recusa rodar sem o perfil `dev` ativo junto, sem a variável `DEMO_SENHA` ou com
  o banco já tendo contas. A senha nunca entra no código, no log nem no repositório.
- `Oportunidades` passou a expor `aceitar` e `recusar`, com as mesmas regras da rota.
- Qualquer novo método `*DeDemonstracao` segue a mesma regra: `@Profile("demo & dev")` e os
  casos de uso de sempre.

## O que não muda

- O `ModulithTest` continua verificando as fronteiras entre os módulos e passa a
  verificar também que `compartilhado` não depende de nenhum outro.
- Todos os controles de segurança do `CLAUDE.md`: autorização que nega por padrão, papel e
  propriedade em toda operação, 404 para recurso invisível, mensagens genéricas, Argon2id,
  tokens só como hash, sessão em cookie.
- O TOTP continua obrigatório para papéis elevados antes do piloto (S3).
- Os schemas do banco (V1) continuam os mesmos. Schema é decisão de armazenamento, e um
  schema não corresponde necessariamente a um módulo:

  | Schema | Usado por |
  |---|---|
  | `identidade` | `identidade` |
  | `nucleo` | `perfil` e `oportunidades` |
  | `pesquisa` | `pesquisa` |
  | `mentoria`, `cargahoraria` | `mentoria` |
  | `auditoria` | `compartilhado` |

## Consequências

- Menos pacotes, menos código de ligação e nenhum estado de eventos para acompanhar
  (publicações incompletas, reprocessamento).
- Uma falha em um passo feito por outro módulo desfaz a operação inteira, porque tudo roda
  na mesma transação. Não há consistência eventual para tratar.
- A tabela `event_publication` deixa de existir e sai da lista de pendências antes do
  piloto.
- O acoplamento entre módulos passa a ser explícito nas chamadas. Se um módulo precisar
  reagir a outro sem depender dele, o caminho é um evento do próprio Spring
  (`ApplicationEventPublisher`), síncrono, e não a volta do registro persistente.
- **Reavaliar** se o número de usuários ou de equipes crescer a ponto de uma operação
  precisar continuar mesmo com a falha de outro módulo.
