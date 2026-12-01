# Tarefa 11 — Perfil e competências (backend e telas)

- **Semana:** SIEPEX · **Branch:** `feature/perfil`, criada a partir da `main` depois do merge da tarefa 10
- **Requisitos:** RF-NUC-08, RF-NUC-09, RN-16, RN-18, RNF-SEG-24, RNF-SEG-37
- **Depende de:** tarefa 10 (frontend de autenticação)

## Objetivo

Cada usuário monta o próprio perfil e escolhe suas competências de uma lista controlada.
É a base do feed por compatibilidade da tarefa seguinte: sem competências no perfil, não
há o que comparar.

## Contexto e decisões já tomadas

- Módulo `perfil` (ADR 0025), schema `nucleo`. Depende só da API pública de `identidade`
  e de `compartilhado`.
- A taxonomia de competências é **fixa, carregada por migração**. A sugestão de
  competências pelos alunos ficou fora do MVP.
- Projeto para o II SIEPEX (05/12): fatia vertical completa, do banco à tela.
- Alunos do técnico integrado ainda não se cadastram (pendência registrada). O perfil
  deve aceitar cursos dos dois níveis mesmo assim.

## O que implementar

### Estrutura (nova migração)
- `nucleo.curso`: `id`, `nome`, `nivel` (`TECNICO_INTEGRADO` ou `SUPERIOR`, com CHECK),
  `codigo` (3 dígitos, o mesmo da matrícula, único e nulo quando não se sabe).
- `nucleo.competencia`: `id`, `nome` (único, sem diferenciar maiúsculas), `area`.
- `nucleo.perfil`: `usuario_id` (chave primária), `nome_exibicao` (2 a 80 caracteres),
  `curso_id` (nulo para servidor), `periodo` (texto curto, opcional),
  `apresentacao` (até 500 caracteres, opcional), `atualizado_em`, `versao`.
- `nucleo.perfil_competencia`: (`usuario_id`, `competencia_id`) como chave primária.
- Sem chave estrangeira para `identidade.usuario`. Schemas diferentes se ligam pela API
  do módulo, como foi feito na auditoria.

### Dados iniciais (na mesma migração)
- **Cursos:** Bacharelado em Ciência da Computação (código `383`, `SUPERIOR`) e os demais
  cursos do campus que você conseguir confirmar. Para os que não puder confirmar, inclua
  um conjunto pequeno com o nome genérico do eixo e código nulo, e liste-os no relatório
  como **[A CONFIRMAR]**.
- **Competências:** de 40 a 60 itens, distribuídos em pelo menos 6 áreas (por exemplo,
  computação, ciências agrárias, ciências biológicas, ciências exatas, engenharias,
  humanas e linguagens). Nomes curtos e concretos, como "Java", "Banco de dados",
  "Análise de solo", "Estatística", "Redação científica" e "Microscopia". Esses dados
  aparecem na demonstração, então devem soar reais para o campus.

### Endpoints (todos autenticados)

| Método | Rota | Comportamento |
|---|---|---|
| `GET` | `/api/v1/me/perfil` | Perfil próprio e lista de competências. 404 se ainda não existe |
| `PUT` | `/api/v1/me/perfil` | Cria ou atualiza nome, curso, período e apresentação |
| `PUT` | `/api/v1/me/competencias` | Recebe a lista completa de ids e substitui a atual |
| `GET` | `/api/v1/perfis/{usuarioId}` | Perfil de outra pessoa: nome, curso, apresentação e competências. **Nunca** matrícula nem e-mail (RNF-SEG-37). 404 se não existe |
| `GET` | `/api/v1/competencias?busca=` | Busca na taxonomia, agrupada por área, com no máximo 50 itens |
| `GET` | `/api/v1/cursos` | Lista de cursos |

### Regras
- Cada usuário só altera o próprio perfil. Não existe rota que receba o id de outra
  pessoa para alteração.
- No máximo 15 competências por perfil (RNF-SEG-24). Acima disso, 422.
- Id de competência inexistente ou repetido na lista: 422, sem gravar nada.
- Aluno precisa informar o curso; servidor não informa.
- Textos sem HTML: guardados e devolvidos como texto puro, com os espaços das pontas
  removidos.
- `GET /me` passa a informar `perfilCompleto: true/false` (nome definido).

### Telas
- **`/perfil`**: formulário com nome, curso (seleção, só para aluno), período,
  apresentação (com contador de caracteres) e competências.
  - As competências são escolhidas por busca com sugestões, aparecem como etiquetas
    removíveis e mostram o contador "x de 15".
  - Salvar mostra uma confirmação.
- **`/perfis/:id`**: visualização do perfil de outra pessoa, só leitura.
- **Depois do login**, se `perfilCompleto` for falso, redirecionar para `/perfil` com o
  aviso "Complete seu perfil para receber sugestões".
- **Área logada (`/`)**: mostra o resumo do perfil (nome, curso e competências) e o
  link para editar.
- Mesmo padrão visual, de acessibilidade e de segurança da tarefa 10.

## Testes obrigatórios
- Criar e atualizar o próprio perfil; reler e conferir os dados.
- 16 competências: 422 e nada gravado. Id inexistente ou repetido: 422.
- `GET /perfis/{id}` não contém matrícula nem e-mail (verificar o JSON inteiro).
- Sem sessão: 401 em todas as rotas.
- Apresentação com 501 caracteres: 422. Aluno sem curso: 422.
- Texto com `<script>` é devolvido como texto, sem transformação.
- A busca de competências encontra itens sem diferenciar maiúsculas e acentos, se for
  viável com um índice simples. Se não for, sem diferenciar só maiúsculas.
- `ModulithTest`: `perfil` depende só de `identidade` (API pública) e `compartilhado`.
- Frontend: o limite de 15 bloqueia a 16ª escolha; o redirecionamento para `/perfil`
  acontece quando o perfil está incompleto.

## Verificação manual
1. Entrar com a conta de teste `202499900001`, ser levado a `/perfil`, preencher e escolher 5 competências.
2. Recarregar a página e conferir que os dados persistem.
3. Abrir `/perfis/<id>` e conferir que não aparecem matrícula nem e-mail.
4. Tirar prints da tela de perfil (celular e desktop) e salvar em `docs/siepex/prints/`.
5. Manter o perfil da conta de teste: ele faz parte dos dados de demonstração.

## Fora do escopo
- Foto de perfil (não haverá fotos no MVP).
- Sugestão de novas competências pelos alunos.
- Controle de visibilidade do perfil (todo perfil é visível só para usuários autenticados).
- Feed por compatibilidade (tarefa 12).

## Critério de pronto
Fluxo completo no navegador, testes do backend e do frontend passando, lint e build limpos.

**Mensagem de commit:** `Perfil e competencias com taxonomia controlada (RF-NUC-08, RF-NUC-09)`
