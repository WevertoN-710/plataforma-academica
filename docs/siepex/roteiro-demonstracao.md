# Roteiro da demonstração (3 a 5 minutos)

A mensagem central: **o servidor publica um projeto com as competências exigidas, o aluno
encontra o projeto pelo feed de compatibilidade, solicita ingresso, o servidor aceita e a
equipe se forma.**

As contas e a recarga dos dados estão em [`README.md`](README.md). Todas as contas usam a
senha de demonstração, que não está escrita aqui.

## Antes de começar

Deixe três janelas abertas em `http://localhost:5173`, cada uma com **sessão própria**:
uma janela normal do Chrome, uma janela anônima do Chrome e uma janela do Edge (ou outro
perfil do Chrome). Duas janelas anônimas do mesmo navegador compartilham a sessão, e o
login de uma derruba o da outra.

1. **Janela A (aluna):** entrar como Luana Cardoso (`202438390001`).
2. **Janela B (servidora):** entrar como Profa. Iracema Duarte
   (`demo.prof.biologia@ifpa.edu.br`), na tela "Meus projetos".
3. **Janela C (reserva):** entrar como Profa. Helena Vasconcelos
   (`demo.prof.computacao@ifpa.edu.br`), na tela "Meus projetos".

## Passo a passo

1. **O problema (30 s).** No campus, alunos e professores não se encontram: o professor
   não sabe quem tem as competências, e o aluno não sabe que o projeto existe.
2. **Feed de compatibilidade (1 min), janela A.** Na página inicial da Luana, mostre
   "Sugestões para você":
   - o projeto da água aparece com **100% compatível**, com as 5 competências em comum;
   - os outros projetos aparecem com 33%, 29% e 25%;
   - explique o cálculo: competências em comum divididas pelo total de competências
     distintas do aluno e do projeto (coeficiente de Jaccard).
3. **Detalhe e solicitação (1 min), janela A.** Abra "Monitoramento da qualidade da água
   do lago da UHE de Tucuruí". Mostre as competências destacadas ("você tem"). Escreva uma
   mensagem curta e clique em **Solicitar ingresso**. A situação muda para "Pendente".
4. **Aceite (1 min), janela B.** Recarregue "Meus projetos" da Iracema. A solicitação da
   Luana aparece com curso, competências e mensagem, mas sem matrícula nem e-mail.
   Clique em **Aceitar Luana Cardoso**.
5. **Equipe formada (30 s), janela A.** Recarregue o projeto. A Luana passa a ver a
   equipe, com o e-mail institucional da Iracema. O contato só aparece para quem participa.
6. **Fechamento (30 s).** Mostre a janela C: a Helena tem duas solicitações pendentes no
   aplicativo da feira e uma equipe já formada na previsão do rio.

## Se algo falhar

| Problema | O que fazer |
|---|---|
| A janela pede login de novo | Use a outra janela já logada, ou entre de novo com a mesma conta. |
| A Luana já solicitou (ensaio anterior) | Faça a demonstração com a Joana (`202438390004`) no projeto da piscicultura (Prof. Raimundo), ou recarregue os dados pelo README antes da apresentação. |
| Erro ao aceitar | Mostre o fluxo pela janela C (Helena), aceitando o Caio ou o Davi no aplicativo da feira. |
| A API não responde | Confira o terminal da API; se caiu, suba de novo com `./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"`. Os dados continuam no banco. |
| Nada funciona | Mostre os prints de `prints/banner/` e explique o fluxo por eles. |

## Lista de verificação antes de sair de casa

- [ ] **Wi-Fi desligado** e tudo funcionando assim (passos abaixo feitos sem internet).
- [ ] Docker Desktop aberto e `docker compose up -d` com `db` e `mail` de pé.
- [ ] Banco recriado e carregado (README), com a mensagem "Carga de demonstração concluída".
- [ ] API rodando **só com o perfil `dev`** (sem `demo`), em `http://localhost:8080`.
- [ ] Frontend rodando (`npm run dev`) em `http://localhost:5173`.
- [ ] Mailpit aberto em `http://localhost:8025` (para mostrar o e-mail de ativação, se perguntarem pelo cadastro).
- [ ] As três janelas já logadas (Luana, Iracema, Helena).
- [ ] Ensaio feito uma vez e banco recarregado depois do ensaio.
- [ ] Carregador do notebook e adaptador de vídeo.
- [ ] Prints do banner copiados para um pendrive, como reserva.
