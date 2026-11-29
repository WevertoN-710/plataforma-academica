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

## Mitigação adotada: recuperação de senha libera o identificador

*Acrescentada em 2026-11-28, na tarefa 07.*

Quando a recuperação de senha é **concluída** (token válido e nova senha gravada), o
contador de tentativas de login do identificador daquela conta é zerado: falhas e
bloqueio da matrícula e do e-mail, que já contam juntos. O contador por IP **não** muda.

Por que isso não desfaz o equilíbrio descrito acima:

- **Só o dono da conta consegue.** Concluir a recuperação exige o token enviado ao e-mail
  institucional. Quem bloqueia a conta de outra pessoa não tem esse e-mail e, portanto,
  não tem como desbloquear nada. Se tivesse, já teria a conta inteira, e o limite de login
  deixaria de ser o problema.
- **Nenhuma tentativa de senha é devolvida a quem ataca.** A senha antiga deixa de valer:
  as falhas que alguém acumulou tentando adivinhá-la não têm mais o que proteger.
- **Pedir o link não basta.** O pedido de recuperação é anônimo e não mexe no contador;
  só a confirmação mexe, e depois de gravar a nova senha (após o commit).
- **O IP de quem errou continua contido.** Se a recuperação zerasse também o contador por
  IP, ela serviria para limpar a origem de quem estava errando contra várias contas. Por
  isso, o IP fica como estava, mesmo que seja o mesmo da pessoa que recuperou a conta.

O que continua possível: depois da recuperação, o atacante pode voltar a errar e bloquear o
login de novo (5 falhas). A pessoa recupera o acesso imediatamente, mas o ataque não acaba.
Contra um ataque insistente, continuam valendo as mitigações futuras abaixo.

Coberto por `RecuperacaoSenhaTest.recuperacaoLiberaOLoginBloqueadoDaContaMasNaoOIpDeQuemErrou`
(a conta bloqueada volta a entrar e o IP de quem errou continua bloqueado) e por
`pedidoDeRecuperacaoSemConfirmarNaoLiberaOLogin`.

## Mitigações futuras

Nenhuma outra é necessária agora. Em ordem de preferência, se o abuso acontecer:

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
  orienta a aguardar o tempo informado na resposta (`Retry-After`), a usar uma sessão
  que já esteja aberta ou a recuperar a senha, que libera o login na hora.
- A trilha de auditoria registra cada tentativa bloqueada com o IP de origem, o que permite
  identificar e tratar o abuso.
- A recuperação de senha (tarefa 07) desfaz o bloqueio do identificador, depois da análise
  registrada em "Mitigação adotada". Ela não desfaz o bloqueio por IP.
- **Reavaliar** se houver relato de abuso ou antes de ampliar o público da plataforma.
