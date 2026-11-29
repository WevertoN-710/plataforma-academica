# Tarefa 03 — Cadastro de servidor

- **Semana:** S2 · **Branch:** `feature/identidade`
- **Requisitos:** RF-NUC-02, RN-01, RN-03
- **Depende de:** tarefa 02 (ativação)

## Objetivo

Docentes e técnicos do IFPA criam conta com o e-mail institucional. Diferente do aluno,
aqui o e-mail é **digitado** pela pessoa, então o sistema precisa validar o domínio.

## Contexto e decisões já tomadas

- O e-mail `@ifpa.edu.br` prova vínculo com o IFPA, não o cargo. A conta recebe apenas o
  papel básico `SERVIDOR`. Coordenação e administração são concedidas por um
  administrador (tarefa 07). Por isso, e-mails de setor também são aceitos: não ganham
  nenhum poder a mais.
- O fluxo de ativação é o mesmo da tarefa 02, reaproveitado.

## O que implementar

### Endpoint
`POST /api/v1/auth/cadastro/servidor` — público, com CSRF.

Corpo: `{ "email": "..." }`

### Validação do e-mail
- Normalizar: remover espaços das pontas e converter para minúsculas com `Locale.ROOT`.
- Aceitar **somente** o domínio exato configurado, padrão `ifpa.edu.br`. Rejeitar
  subdomínios, inclusive `aluno.ifpa.edu.br`.
- Parte local com 1 a 64 caracteres, apenas `a-z`, `0-9`, `.`, `_` e `-`.
  Rejeitar `+` (evita contas duplicadas por alias).
- Domínio configurável em `plataforma.identidade.cadastro.dominio-servidor`.
- Formato inválido: **400**. Validação de formato não revela se a conta existe.

### Fluxo
Idêntico ao do aluno: sempre **202** com mensagem genérica, limites por e-mail e por IP
(chaves separadas das do aluno), token com hash, validade de 30 minutos, envio após o
commit, link com o token no fragmento.

### Estrutura
- `cadastro_pendente` precisa distinguir aluno de servidor. Se for necessário alterar a
  estrutura, siga a regra de migrações do `CLAUDE.md`: a V2 ainda não foi publicada e
  pode ser corrigida no próprio arquivo; depois, `./mvnw clean` e recriação do banco local.
- Para servidor, a matrícula fica nula.

### Ativação
- O endpoint da tarefa 02 passa a tratar os dois tipos.
- Servidor: cria `Usuario` com tipo `SERVIDOR` e um registro em `papel_usuario` com papel
  `SERVIDOR` (sem curso, `concedido_por` nulo por ser automático), na mesma transação.
- Regra de senha adicional para servidor: não pode conter a parte local do e-mail.

## Testes obrigatórios

- E-mail válido `fulano.silva@ifpa.edu.br`: 202 e e-mail enviado.
- `FULANO@IFPA.EDU.BR` é normalizado e tratado como o mesmo endereço.
- Rejeitados com 400: `x@gmail.com`, `x@aluno.ifpa.edu.br`, `x@campus.ifpa.edu.br`,
  `x+teste@ifpa.edu.br`, `@ifpa.edu.br`, e-mail com parte local de 65 caracteres.
- E-mail já cadastrado: 202, resposta idêntica à de e-mail novo, e nenhum e-mail enviado.
- Ativação de servidor: `Usuario` tipo `SERVIDOR` e papel `SERVIDOR` criados juntos.
- Senha contendo a parte local do e-mail: 422.

## Verificação manual

Cadastrar `teste.servidor@ifpa.edu.br`, ativar pelo link do Mailpit e conferir no banco o
usuário e o papel. Tentar `teste@gmail.com` e confirmar o 400.

## Fora do escopo

Concessão de coordenação e administração (tarefa 07).

## Critério de pronto

Testes passando, verificação manual com evidência, ativação unificada para os dois tipos.

**Mensagem de commit:** `Cadastro de servidor com validacao de dominio (RF-NUC-02)`
