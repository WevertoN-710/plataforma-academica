# ADR 0026 — Risco aceito: bloqueio proposital do login de outra pessoa

- **Status:** Aceita
- **Data:** 2026-11-25
- **Módulo:** identidade

## Contexto

O login limita as tentativas por identificador (RNF-SEG-05): depois de 5 falhas em 15
minutos, o identificador fica bloqueado por 1 minuto, e cada falha seguinte dobra o
bloqueio, até 15 minutos. O bloqueio vale para qualquer identificador, exista ou não a
conta, para não revelar quais existem (RN-03).

O limite não sabe quem está errando. Quem conhece a matrícula ou o e-mail de alguém, que
não são dados secretos, pode errar a senha de propósito e impedir essa pessoa de entrar.
Errando uma vez a cada fim de bloqueio, mantém a conta bloqueada **por até 15 minutos de
cada vez**, enquanto insistir. A matrícula e o e-mail do mesmo aluno contam juntos, então
trocar de identificador não ajuda a vítima.

O que o ataque **não** consegue:

- entrar na conta, ver dados ou alterar qualquer coisa;
- derrubar quem já está dentro: o bloqueio só afeta novos logins, e as sessões abertas
  continuam valendo;
- prolongar o bloqueio insistindo durante ele: tentativa bloqueada não conta como falha;
- bloquear muitas contas a partir do mesmo IP: o limite por IP (20 falhas em 15 minutos)
  interrompe a origem. Quem controla vários IPs contorna esse limite.

## Decisão

Aceitar o risco. Sem o limite por identificador, um ataque distribuído por vários IPs
poderia testar senhas de uma conta sem freio, e esse dano (acesso indevido) é maior e menos
reversível do que o da indisponibilidade temporária do login.

O bloqueio é sempre temporário: nenhuma conta fica bloqueada até que um administrador
intervenha, o que tornaria o ataque mais barato e mais duradouro.

## Mitigações futuras

Nenhuma é necessária agora. Em ordem de preferência, se o abuso acontecer:

1. **Dispositivo conhecido:** depois de um login certo, um cookie assinado, `HttpOnly` e de
   longa duração identifica o navegador para aquela conta. Tentativas com esse cookie têm
   contador próprio, e o bloqueio causado por terceiros deixa de atingir a pessoa.
2. **Contagem por identificador e IP juntos,** com um limite por identificador bem mais alto
   por cima. Reduz o alcance do ataque, mas dá mais tentativas a quem usa vários IPs.
3. **Desafio (captcha) no lugar do bloqueio** a partir da quinta falha. Depende de serviço
   externo ou de componente próprio e tem custo de acessibilidade e de privacidade.
4. **Aviso por e-mail ao dono da conta** quando houver bloqueios repetidos, sem link e com
   limite de envio, para o aviso não virar outra forma de incômodo.
5. **Alerta para a administração** a partir dos eventos `LOGIN_FALHA` com motivo `BLOQUEIO`.
   Hoje o evento guarda o IP de origem, mas não a conta visada.

O segundo fator (S3) não resolve este risco: o bloqueio acontece antes dele.

## Consequências

- Uma pessoa pode ficar temporariamente sem conseguir entrar por ação de outra. O atendimento
  orienta a aguardar o tempo informado na resposta (`Retry-After`) ou a usar uma sessão
  que já esteja aberta.
- A trilha de auditoria registra cada tentativa bloqueada com o IP de origem, o que permite
  identificar e tratar o abuso.
- A recuperação de senha (tarefa 07) **não** deve desfazer o bloqueio sozinha sem análise:
  isso mudaria o equilíbrio descrito aqui.
- **Reavaliar** se houver relato de abuso ou antes de ampliar o público da plataforma.
