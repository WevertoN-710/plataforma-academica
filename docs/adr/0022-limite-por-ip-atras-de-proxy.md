# ADR 0022 — Limite por IP atrás de proxy reverso

- **Status:** Pendente — decidir e implementar até a S6
- **Data:** 2026-09-27
- **Módulo:** identidade (afeta qualquer limite por IP futuro)

## Contexto

O cadastro de aluno (RF-NUC-01) limita pedidos por IP de origem. O
`LimitadorDeTentativas` recebe o IP a partir de `HttpServletRequest.getRemoteAddr()`
e ignora de propósito os cabeçalhos `X-Forwarded-For`, `X-Forwarded-Host` e
`Forwarded`.

No ambiente atual isso está correto: a API recebe as conexões diretamente, então
`remoteAddr` é o IP real do cliente. Se esses cabeçalhos fossem confiados, qualquer
cliente poderia forjar um IP diferente a cada requisição e escapar do limite.

A publicação atrás de um proxy reverso está prevista para a S6. A partir daí,
todas as conexões chegam à API vindas do proxy, e `remoteAddr` passa a ser sempre
o IP dele. O limite por IP passará a valer para todos os usuários juntos: poucos
pedidos legítimos bastarão para esgotar a cota, e todos passarão a receber 429.

## Decisão (pendente)

Ao publicar atrás de proxy, habilitar o `ForwardedHeaderFilter` do Spring
(`server.forward-headers-strategy: framework`) **somente no perfil de implantação
com proxy confiável**. O proxy deve sobrescrever, e não apenas acrescentar, os
cabeçalhos `X-Forwarded-*` recebidos do cliente.

O suporte a cabeçalhos encaminhados **nunca** deve ser ligado por padrão nem no
perfil de desenvolvimento, pelo motivo descrito no contexto.

Para fechar a decisão ainda falta definir:

- qual proxy será usado e como ele reescreve os cabeçalhos;
- o nome do perfil (ex.: `producao`) e onde ele é ativado;
- um teste que prove que, sem o perfil, um `X-Forwarded-For` forjado é ignorado,
  e que, com o perfil, o IP do cliente é usado.

## Consequências

- Até a S6, nada muda: o comportamento atual é o correto.
- Se a publicação atrás de proxy acontecer sem esta decisão implementada, o
  cadastro de aluno fica indisponível para usuários legítimos assim que o limite
  por IP for atingido.
- O `ForwardedHeaderFilter` também afeta o esquema e o host vistos pela aplicação.
  Os links enviados por e-mail não dependem disso, porque usam `plataforma.url-base-web`
  (RNF-SEG-22).
