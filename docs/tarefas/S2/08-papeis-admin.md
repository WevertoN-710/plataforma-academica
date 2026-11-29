# Tarefa 08 — Papéis, primeiro administrador e suspensão

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-15, RN-19, RN-20, RNF-SEG-06
- **Depende de:** tarefa 06

## Objetivo

Criar o primeiro administrador sem expor nenhuma tela para isso, e permitir que o
administrador conceda e revogue papéis e suspenda contas.

## Contexto e decisões já tomadas

- ADR-08: o primeiro administrador **nunca** é criado por interface web.
- Papéis elevados são concedidos manualmente por um administrador, com auditoria.
- Coordenação é sempre vinculada a um curso. A tabela de cursos só chega na S3: por
  enquanto `curso_id` é gravado sem chave estrangeira, que será adicionada na S3.

## O que implementar

### Primeiro administrador por linha de comando
- Ao iniciar a aplicação com o argumento `--promover-admin=<email>`, a aplicação promove
  a conta indicada a `ADMIN` e **encerra em seguida**, sem subir o servidor web.
- Só funciona se ainda **não existir nenhum** administrador ativo. Se existir, recusa e
  encerra com código de erro.
- A conta precisa existir, ser do tipo `SERVIDOR` e estar `ATIVA`. Não cria conta nem
  mexe em senha.
- Registra `PAPEL_CONCEDIDO` na auditoria com ator nulo e origem `linha_de_comando`.
- Documentar o comando exato no `README.md` da raiz.

### Endpoints de administração (todos exigem `ROLE_ADMIN`)
- `GET /api/v1/admin/usuarios?busca=` — busca por matrícula ou e-mail, paginação com
  no máximo 50 itens. Retorna id, tipo, status, papéis ativos.
- `POST /api/v1/admin/usuarios/{id}/papeis` — corpo `{ "papel": "COORDENACAO" | "ADMIN",
  "cursoId": "..." }`. `cursoId` obrigatório para coordenação e proibido para admin.
- `DELETE /api/v1/admin/usuarios/{id}/papeis/{papelId}` — revoga (preenche
  `revogado_em`; nunca apaga a linha).
- `POST /api/v1/admin/usuarios/{id}/suspensao` e `/reativacao`.

### Regras
- Conceder ou revogar papel e suspender conta **encerram todas as sessões** do usuário
  afetado, para que as permissões novas valham imediatamente.
- Um administrador não pode revogar o próprio papel se for o último administrador ativo.
- Um administrador não pode suspender a si mesmo.
- Conta suspensa não entra (já coberto pela tarefa 06).

### Auditoria
`PAPEL_CONCEDIDO`, `PAPEL_REVOGADO`, `CONTA_SUSPENSA`, `CONTA_REATIVADA`, com o
administrador como ator e o usuário afetado como alvo.

## Testes obrigatórios

- Comando de promoção: funciona na primeira vez; recusa quando já existe admin; recusa
  conta de aluno, inexistente ou não ativa.
- Matriz de autorização para os quatro endpoints: sem sessão **401**, aluno **403**,
  servidor **403**, admin **200/204**.
- Coordenação sem `cursoId` e admin com `cursoId`: 400.
- Concessão encerra as sessões do usuário afetado.
- Último administrador não consegue revogar o próprio papel.
- Revogação preserva a linha com `revogado_em` preenchido.

## Verificação manual

1. Ativar uma conta de servidor (tarefa 03).
2. Rodar o comando de promoção e confirmar o papel no banco.
3. Rodar de novo e confirmar a recusa.
4. Logar com essa conta e chamar `GET /api/v1/admin/usuarios`.

## Fora do escopo

Tela de administração (S3 ou depois). Segundo fator obrigatório para admin (S3).

## Critério de pronto

Testes passando, verificação manual com evidência, comando documentado no README.

**Mensagem de commit:** `Papeis, primeiro administrador e suspensao de contas (RF-NUC-15)`
