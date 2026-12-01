# Tarefa 12 — Módulo I: projetos, solicitações, equipe e feed

- **Semana:** SIEPEX · **Branch:** `feature/modulo-pesquisa`, criada a partir da `main` depois do merge das tarefas 10 e 11
- **Requisitos:** RF-PES-01 a 08, RF-NUC-11, RN-04, RN-05, RN-06, RN-08, RN-09, RN-10, RN-15, RN-21, RNF-SEG-06, RNF-SEG-30
- **Depende de:** tarefa 11 (perfil e competências)
- **Duas partes:** a **12a** é obrigatória e é o fluxo central do módulo. A **12b**, o feed por compatibilidade, só começa depois que a 12a estiver aprovada e com commit. Cada parte tem o seu próprio relatório e o seu próprio commit.

## Objetivo

Demonstrar no II SIEPEX (05/12) o fluxo completo da cooperação científica: o servidor
publica um projeto com as competências exigidas, o aluno encontra o projeto, solicita
ingresso, o servidor aceita e a equipe se forma.

## Contexto e decisões já tomadas (escopo reduzido para o SIEPEX)

- **Só servidores publicam projetos.** Propostas de alunos com moderação ficam para
  depois do SIEPEX.
- **Sem mural de recados.** A equipe é a lista de participantes com o contato
  institucional, visível somente para quem participa do projeto (RN-15).
- **Sem papéis elevados:** nada de coordenação ou administração nesta tarefa.
- **Módulos (ADR 0025):** `oportunidades` guarda o que é genérico (oportunidade,
  competências exigidas, solicitação, participantes, feed). `pesquisa` guarda o que é
  próprio de projeto de pesquisa ou extensão e expõe as rotas `/projetos`. Se, durante a
  implementação, a divisão em dois módulos custar mais do que ajudar, **pare e pergunte
  antes** de juntar tudo num só.
- Schema `nucleo` para `oportunidades` e schema `pesquisa` para `pesquisa`.

---

## Parte 12a — Fluxo central (obrigatória)

### Estrutura (nova migração)
- `nucleo.oportunidade`:
  - `id`, `tipo` (CHECK `PESQUISA`), `autor_id`
  - `titulo` (5 a 120 caracteres), `descricao` (até 2000)
  - `status` (`ABERTA` ou `ENCERRADA`), `vagas` (1 a 20), `inscricoes_ate` (data, opcional)
  - `criado_em`, `versao`
- `nucleo.oportunidade_competencia`: (`oportunidade_id`, `competencia_id`), com no máximo
  10 competências por oportunidade (RNF-SEG-24).
- `nucleo.solicitacao`:
  - `id`, `oportunidade_id`, `solicitante_id`, `mensagem` (até 500, opcional)
  - `status` (`PENDENTE`, `ACEITA`, `RECUSADA` ou `CANCELADA`)
  - `criada_em`, `respondida_em`
  - **Índice único parcial:** uma solicitação `PENDENTE` por aluno e oportunidade (RN-05).
- `nucleo.participante`: (`oportunidade_id`, `usuario_id`), `papel` (`AUTOR` ou `MEMBRO`),
  `entrou_em`. O autor entra como `AUTOR` na mesma transação da publicação.
- `pesquisa.projeto`: `oportunidade_id` (chave primária), `modalidade` (`PESQUISA` ou
  `EXTENSAO`), `area`, `orientador_nome` (opcional).

### Endpoints (todos autenticados)

| Método | Rota | Quem | Comportamento |
|---|---|---|---|
| `GET` | `/api/v1/projetos?busca=&area=&page=` | Todos | Projetos `ABERTA`, mais recentes primeiro, no máximo 50 por página |
| `GET` | `/api/v1/projetos/{id}` | Todos | Detalhe, competências exigidas, **competências em comum com o meu perfil**, vagas restantes, situação da minha solicitação |
| `POST` | `/api/v1/projetos` | Servidor | Publica. Aluno recebe 403 |
| `POST` | `/api/v1/projetos/{id}/encerramento` | Autor | Encerra as inscrições |
| `GET` | `/api/v1/me/projetos` | Servidor | Projetos que publiquei, com o número de solicitações pendentes |
| `POST` | `/api/v1/projetos/{id}/solicitacoes` | Aluno | Solicita ingresso, com mensagem opcional |
| `GET` | `/api/v1/projetos/{id}/solicitacoes` | Autor | Solicitações recebidas, com nome, curso e competências do solicitante (sem matrícula nem e-mail) |
| `DELETE` | `/api/v1/solicitacoes/{id}` | Solicitante | Cancela uma solicitação pendente |
| `POST` | `/api/v1/solicitacoes/{id}/aceite` | Autor | Aceita: cria o participante `MEMBRO` |
| `POST` | `/api/v1/solicitacoes/{id}/recusa` | Autor | Recusa |
| `GET` | `/api/v1/me/solicitacoes` | Aluno | Minhas solicitações e a situação de cada uma |
| `GET` | `/api/v1/projetos/{id}/equipe` | Participantes | Nome, papel e e-mail institucional dos participantes (RN-15). Quem não participa recebe 404 |

### Regras
- Aluno não solicita no próprio projeto nem onde já é participante (RN-04).
- No máximo 5 solicitações pendentes por aluno (RN-06): a sexta recebe 422.
- Projeto `ENCERRADA` ou com `inscricoes_ate` vencida não aceita solicitações (RN-10): 422.
- **Aceite numa única transação, com bloqueio da oportunidade:** confere a vaga, cria o
  participante e marca a solicitação como aceita. Sem vaga, responde 409 (RN-08,
  RNF-SEG-30).
- Somente o autor gerencia solicitações. Para qualquer outra pessoa, a solicitação
  "não existe": 404, não 403 (RNF-SEG-06, regra do `CLAUDE.md`).
- Aceitar ou recusar solicitação que não está pendente: 409.
- Projeto sem perfil completo do aluno: a solicitação é aceita normalmente. O perfil
  incompleto só atrapalha o feed.
- Auditoria: `PROJETO_PUBLICADO`, `SOLICITACAO_ACEITA` e `SOLICITACAO_RECUSADA`, sem
  textos livres nos detalhes.

### Telas
- **Cabeçalho com navegação** por tipo de conta:
  - Aluno: Projetos · Minhas solicitações · Perfil · Sair
  - Servidor: Projetos · Meus projetos · Publicar projeto · Perfil · Sair
- **`/projetos`:** lista em cartões (título, modalidade, área, vagas restantes, até 4
  competências), com busca por texto.
- **`/projetos/:id`:** detalhe com as competências exigidas, as competências em comum
  destacadas e o botão **Solicitar ingresso** (com campo de mensagem). Mostra a situação
  da minha solicitação, quando existir. Para participantes, mostra a **equipe** com os
  e-mails institucionais.
- **`/projetos/novo`** (servidor): formulário com título, descrição, modalidade, área,
  orientador, vagas, prazo e competências. Usa o mesmo seletor de competências do perfil,
  com limite de 10.
- **`/meus-projetos`** (servidor): meus projetos; cada um mostra as solicitações pendentes
  com nome, curso e competências do aluno, e os botões **Aceitar** e **Recusar**.
- **`/minhas-solicitacoes`** (aluno): lista com a situação de cada solicitação e a opção
  de cancelar as pendentes.
- Mesmo padrão visual, de acessibilidade e de segurança das tarefas 10 e 11.

### Testes obrigatórios
- **Matriz de autorização** para cada endpoint novo, nos casos sem sessão, aluno,
  servidor autor e servidor não autor. Os códigos devem seguir a tabela e as regras acima.
- Aluno tentando publicar: 403. Servidor tentando solicitar: 403.
- Solicitação duplicada pendente: 409 ou 422, sem duplicar nada. Sexta pendente: 422.
- **Concorrência:** dois aceites simultâneos para a última vaga resultam em exatamente
  um sucesso e um 409. Prove que o teste detecta o problema, desligando o bloqueio de
  propósito.
- A equipe não aparece para quem não participa (404). A lista de solicitações vista pelo
  autor não contém matrícula nem e-mail.
- `ModulithTest` continua passando, com as dependências entre módulos coerentes com o
  ADR 0025.
- Frontend: botão de solicitar some depois de solicitar; aceite atualiza a lista; a
  navegação muda conforme o tipo de conta.

### Verificação manual
1. Servidor publica um projeto com 3 competências e 1 vaga.
2. Aluno com perfil preenchido abre o projeto, vê as competências em comum e solicita.
3. Servidor aceita em `/meus-projetos`. O aluno passa a ver a equipe com o e-mail do servidor.
4. Um segundo aluno solicita. O aceite falha por falta de vaga, com mensagem clara.
5. Prints de `/projetos`, `/projetos/:id` e `/meus-projetos` (celular e desktop) em
   `docs/siepex/prints/`.

**Mensagem de commit (12a):** `Modulo I: publicacao de projetos, solicitacoes e equipe (RF-PES-01 a 08)`

---

## Parte 12b — Feed por compatibilidade (depois da 12a aprovada)

### O que implementar
- `GET /api/v1/feed` (aluno): projetos `ABERTA` com inscrições em dia, **excluindo** os
  do próprio aluno e aqueles em que ele já solicitou ou participa (RN-21).
- Ordenação pelo **coeficiente de Jaccard** entre as competências do perfil (P) e as
  exigidas pelo projeto (O): `J = |P ∩ O| / |P ∪ O|`. Empates pela data de publicação mais
  recente. No máximo 20 itens.
- Cada item traz o percentual (arredondado para inteiro) e a lista de competências em comum.
- Perfil sem competências: o feed devolve a lista em ordem de publicação, com o aviso
  `semCompetencias: true`.
- **Tela:** na área logada do aluno (`/`), o bloco **"Sugestões para você"** mostra os
  cartões com o percentual em destaque ("72% compatível") e as competências em comum.
  Com perfil sem competências, mostra um convite para completar o perfil.

### Testes obrigatórios
- Valores exatos: perfil {A, B, C} e projeto {A, C, D, E} resultam em 40%.
- Ordenação por compatibilidade e desempate por data.
- Exclusão dos projetos já solicitados, dos que participa e dos encerrados.
- Feed de servidor: 403.

**Mensagem de commit (12b):** `Feed de oportunidades por compatibilidade de competencias (RF-NUC-11)`

## Fora do escopo
- Propostas de alunos com moderação, mural de recados, remoção de participantes, coautoria.
- Módulo II (mentoria): no SIEPEX, aparece só como protótipo visual.
