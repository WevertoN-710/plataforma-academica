# Tarefa 04 — Simplificação da arquitetura

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Registro:** ADR 0025
- **Depende de:** tarefa 03

## Objetivo

Reduzir a complexidade da arquitetura para o tamanho real do projeto, **sem perder nenhum
controle de segurança**, antes que outras partes sejam construídas sobre ela.

## Contexto e decisões já tomadas

A régua da decisão: complexidade que protege pessoas fica; complexidade que protege a
arquitetura contra um futuro hipotético sai. O projeto é tocado por uma equipe pequena,
com poucas horas por semana, para algumas centenas de usuários.

### O que muda
1. **Módulos: de 13 para 6.**
   - `identidade` — contas, cadastro, ativação, login, sessão, senhas, TOTP, papéis
   - `perfil` — perfis, cursos, disciplinas e competências
   - `oportunidades` — oportunidade genérica, solicitações, vínculos, mural e feed
   - `pesquisa` — módulo I
   - `mentoria` — módulo II, incluindo carga horária por enquanto
   - `compartilhado` — segurança, tratamento de erros, auditoria e envio de notificações.
     **Não pode depender de nenhum outro módulo.**
   - A moderação (denúncias) terá lugar próprio quando for construída: não pode ficar em
     `compartilhado`, porque precisaria depender de `identidade` e criaria um ciclo.
2. **Sem registro persistente de eventos do Spring Modulith.** Módulos se comunicam por
   chamadas diretas à API pública do outro módulo, dentro da transação. Isso também
   resolve a pendência da tabela `event_publication`, que era criada pela biblioteca fora
   das migrações. Os mecanismos do próprio Spring (por exemplo, `@TransactionalEventListener`
   para enviar e-mail depois do commit) continuam permitidos.
3. **Camadas proporcionais.** Módulos com regra de negócio mantêm `web`, `aplicacao`,
   `dominio` e `infra`. Módulos simples podem ter só `web` e `aplicacao`.

### O que não muda
- O `ModulithTest` continua verificando as fronteiras entre os módulos.
- Todos os controles de segurança do `CLAUDE.md`.
- O TOTP continua obrigatório para papéis elevados antes do piloto (S3).

## O que implementar

### Dependências
- Remover `spring-modulith-starter-jdbc` e as dependências do Modulith que existem só para
  eventos, observabilidade e endpoint do Actuator. Manter o que o `ModulithTest` precisa.
- Remover do `application.yml` a propriedade `spring.modulith.events.jdbc-schema-initialization`.
- Se algum código atual usa o barramento de eventos do Modulith, trocar por chamada direta
  ou pelo mecanismo equivalente do próprio Spring, e informar no relatório.

### Banco local
- A tabela `event_publication` foi criada pela biblioteca, não por migração. Remova-a do
  banco local. Como é uma operação irreversível, **peça autorização antes** de executar.

### Documentação
- Criar `docs/adr/0025-simplificacao-da-arquitetura.md` registrando o que muda, o que não
  muda e o motivo, no formato dos ADRs existentes.
- Atualizar o `CLAUDE.md`: lista de módulos, regra de comunicação por chamada direta,
  regra de camadas proporcionais e a observação sobre moderação.

## Testes obrigatórios

- Suíte completa passando, incluindo o `ModulithTest`.
- A aplicação sobe sem a tabela `event_publication` e sem erro no log.

## Verificação manual

Subir a aplicação, confirmar no log que não há mais referência ao registro de eventos, e
fazer um cadastro de aluno com ativação para confirmar que o envio de e-mail continua
funcionando.

## Fora do escopo

Criar os pacotes vazios dos módulos novos. Cada módulo nasce na tarefa que o usar.

## Critério de pronto

Dependências removidas, tabela removida, ADR 0025 e `CLAUDE.md` atualizados, suíte passando.

**Mensagem de commit:** `Simplificacao da arquitetura: seis modulos e sem eventos persistentes (ADR 0025)`
