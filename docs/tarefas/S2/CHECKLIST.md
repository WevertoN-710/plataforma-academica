# Checklist da S2 — roteiro de execução

## Uma única vez, no início

- [ ] Arquivos das tarefas em `C:\dev\plataforma\docs\tarefas\`
- [ ] Na branch certa: `git branch` mostra `* feature/identidade`
- [ ] Docker de pé: `docker compose ps` com `db` e `mail` em execução
- [ ] No Claude Code, dentro de `C:\dev\plataforma`, enviar:

  > Leia docs/tarefas/README.md. Acrescente ao CLAUDE.md uma seção "Tarefas" dizendo que
  > toda tarefa em docs/tarefas/ segue o protocolo desse README, inclusive o formato do
  > relatório e a regra de só commitar após "Aprovado. Faça o commit.". Depois faça o
  > commit dos arquivos de docs/tarefas e do CLAUDE.md com a mensagem
  > "Tarefas da S2 e protocolo de execucao".

## Ciclo de cada tarefa

Repita para 02, 03, 04, 05, 06, 07 e 08, nesta ordem.

1. [ ] `git status` limpo
2. [ ] No Claude Code: `Execute docs/tarefas/S2/<arquivo>.md`
3. [ ] Ler o relatório inteiro, com atenção às seções 4 e 5
4. [ ] Conferir o que mudou: `git status` e `git diff --stat`
5. [ ] Decidir:
   - **Tudo certo** → enviar `Aprovado. Faça o commit.`
   - **Algo a corrigir ou decidir** → trazer o relatório para a conversa de planejamento
6. [ ] Marcar a tarefa como feita aqui embaixo

### Quando trazer para a conversa de planejamento

Traga o relatório se qualquer uma destas acontecer:
- A seção 5 ("Pontos que precisam de decisão sua") não diz "Nenhum"
- Algum teste falhou ou foi desativado
- Ele alterou algo fora do escopo da tarefa
- Apareceu dependência nova não autorizada
- Houve mudança em regra de segurança, em migração ou em `SecurityConfig` que você não
  esperava
- Você não entendeu alguma parte do que foi feito

Se nada disso ocorrer, aprove e siga.

## Observações por tarefa

**02 — Ativação**
- [ ] Concluída
- Ele vai adicionar a dependência `bcprov-jdk18on` (autorizada) e uma lista de senhas
  comuns. Confira a fonte e a licença citadas no topo do arquivo da lista.

**03 — Cadastro de servidor**
- [ ] Concluída
- Pode alterar a V2 (permitido, ainda não publicada). Se alterar, ele deve rodar
  `./mvnw clean` e recriar o banco local. Confirme no relatório.

**04 — Auditoria**
- [ ] Concluída
- Teste você mesmo: `DELETE FROM auditoria.evento_auditoria;` pelo psql precisa falhar.

**05 — Login e sessão**
- [ ] Concluída
- Depois dela, a aplicação precisa do perfil `dev` para rodar localmente. No IntelliJ:
  menu de execução (ao lado do triângulo verde) → **Edit Configurations** →
  `PlataformaApplication` → campo **Active profiles** → `dev` → OK.
- Confira no log que **não aparece mais** `Using generated security password`.

**06 — Recuperação de senha**
- [ ] Concluída (ou movida para S3)

**07 — Papéis e administrador**
- [ ] Concluída (ou movida para S3)
- Depois dela, promova a sua própria conta de servidor a administrador usando o comando
  documentado no README.

**08 — CI e pull request**
- [ ] Concluída
- Depois do push feito por ele, no GitHub:
  1. **Compare & pull request** → **Create pull request**
  2. Esperar os dois jobs (`api` e `web`) ficarem verdes na aba **Checks**
  3. Settings → Rules → Rulesets → `protecao-main` → marcar
     **Require status checks to pass** → adicionar `api` e `web` → Save
  4. Voltar ao pull request → **Merge**
  5. No PowerShell: `git checkout main`, `git pull`, `git branch -d feature/identidade`

## Fim da semana

- [ ] Pull request integrado na `main`
- [ ] Trazer para a conversa de planejamento: o que ficou pronto, o que passou para a S3 e
  as pendências registradas nos relatórios. Com isso, geramos as tarefas da S3.
