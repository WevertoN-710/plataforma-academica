# Tarefa 05 — Auditoria básica

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-17, RNF-SEG-11, RNF-SEG-29, RNF-PRI-03
- **Depende de:** tarefa 04 (simplificação)

## Objetivo

Criar a trilha de auditoria antes do login, para que as ações sensíveis das próximas
tarefas (login, falhas, troca de senha, concessão de papel) já sejam registradas desde o
primeiro dia.

## Contexto e decisões já tomadas

- Pela ADR 0025, a auditoria fica no módulo `compartilhado`, que não depende de nenhum
  outro módulo. Os demais módulos a chamam diretamente pela API pública.
- A trilha é **somente de inclusão**: nenhum registro pode ser alterado ou apagado, nem
  pela própria aplicação.
- Os usuários de banco separados (`app_migrador`, `app_runtime`) só virão na S6. Até lá, a
  proteção contra alteração é feita por gatilho no próprio banco, que vale para qualquer
  usuário.

## O que implementar

### Estrutura (nova migração)
Tabela `auditoria.evento_auditoria`:
- `id` UUID, `ocorrido_em` TIMESTAMPTZ com padrão `now()`
- `ator_id` UUID nulo (ações anônimas ou de sistema)
- `acao` texto obrigatório (ex.: `CONTA_ATIVADA`, `LOGIN_FALHA`)
- `alvo_tipo` e `alvo_id` nulos
- `origem_ip` texto de até 45 caracteres (comporta IPv6)
- `resultado` com CHECK em `SUCESSO` ou `FALHA`
- `detalhes` JSONB nulo
- Índices em `ocorrido_em` e `ator_id`
- **Gatilho** que lança exceção em qualquer `UPDATE` ou `DELETE` na tabela.

### API pública
- Interface em `compartilhado` para registrar eventos, chamada diretamente pelos outros
  módulos (sem barramento de eventos, conforme ADR 0025).
- Registro de ação **bem-sucedida** participa da transação da ação: se a ação for desfeita,
  o registro também é; se o registro falhar, a ação falha.
- Registro de **falha** (ex.: login incorreto, que não tem transação de negócio) é gravado
  em transação própria, para não se perder.
- Siga o ADR 0023 para escolher entre JPA e `JdbcClient`.

### O que nunca entra na auditoria
Senhas, tokens, hashes, conteúdo de mensagens e o corpo das requisições. Os `detalhes`
guardam apenas metadados (tipo de conta, motivo da falha, papel concedido).

### Integração com o que já existe
- Cadastro solicitado (aluno e servidor): `CADASTRO_SOLICITADO`, ator nulo, com IP e o
  tipo de conta nos detalhes. Não gravar matrícula nem e-mail.
- Ativação: `CONTA_ATIVADA`, com o novo usuário como ator e alvo.

## Testes obrigatórios

- Evento registrado com todos os campos esperados.
- `UPDATE` e `DELETE` diretos na tabela falham por causa do gatilho.
- Se a ativação falhar depois do registro, o evento também é desfeito.
- Nenhum evento contém senha, token ou hash (inspecionar os `detalhes` gravados nos testes
  das tarefas 01 a 03).
- `ModulithTest` continua passando, com `identidade` dependendo só da API pública de `compartilhado`.

## Verificação manual

Fazer um cadastro e uma ativação e consultar `auditoria.evento_auditoria`. Tentar
`DELETE FROM auditoria.evento_auditoria;` pelo `psql` e confirmar que o banco recusa.

## Fora do escopo

Tela e endpoint de consulta da auditoria (S3 ou depois). Retenção e expurgo de IP
(etapa de LGPD).

## Critério de pronto

Tabela criada por migração, gatilho funcionando, eventos de cadastro e ativação gravados,
testes passando.

**Mensagem de commit:** `Trilha de auditoria somente de inclusao (RF-NUC-17)`
