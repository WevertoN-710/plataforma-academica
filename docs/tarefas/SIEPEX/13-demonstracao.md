# Tarefa 13 — Dados de demonstração, prints e roteiro do SIEPEX

- **Semana:** SIEPEX · **Branch:** `feature/demonstracao`, criada a partir da `main`
- **Depende de:** tarefa 12a (a 12b é desejável, mas não obrigatória)

## Objetivo

Deixar o sistema pronto para ser apresentado: um banco limpo com dados realistas, contas
de demonstração com senha conhecida, os prints finais para o banner e um roteiro da
demonstração ao vivo.

## O que implementar

### Carga de demonstração
- Um carregador ativado **somente** pelo perfil `demo`, que:
  - recusa rodar se o perfil `dev` não estiver ativo junto ou se o banco já tiver contas,
    para nunca rodar por engano em outro ambiente;
  - cria os dados pelos próprios casos de uso ou repositórios da aplicação, gerando as
    senhas com o mesmo `PasswordEncoder`. Nada de SQL com hash copiado.
- **Contas** (senha única de demonstração, definida por variável de ambiente
  `DEMO_SENHA` e nunca escrita no código):
  - 3 servidores, de áreas diferentes (computação, agrárias, biologia), com e-mails
    `@ifpa.edu.br` claramente fictícios (por exemplo, `demo.prof.computacao@ifpa.edu.br`);
  - 6 alunos do superior com matrículas fictícias **válidas no formato** (por exemplo,
    `2024383900xx`).
- **Perfis:** nomes fictícios plausíveis, cursos e de 4 a 8 competências cada, escolhidas
  para que o feed mostre compatibilidades bem diferentes entre si.
- **Projetos:** de 6 a 8, de pesquisa e de extensão, com temas realistas para a região
  de Tucuruí (por exemplo: monitoramento da qualidade da água do lago da UHE, sistema de
  apoio à agricultura familiar, levantamento da fauna local, aplicativo para a feira
  municipal). Vagas variadas e um projeto já encerrado.
- **Situações:** algumas solicitações pendentes, uma aceita (para a equipe aparecer) e uma
  recusada.
- Os nomes, e-mails e matrículas devem ser **obviamente fictícios**: nenhuma pessoa real.

### Banco limpo
- Recriar o banco local do zero antes da carga. **Peça autorização antes**: a operação
  apaga todos os dados locais, inclusive a trilha de auditoria.
- Documentar em `docs/siepex/README.md` como recriar e carregar, para repetir no dia da
  apresentação.

### Prints finais para o banner
Com os dados de demonstração, em `docs/siepex/prints/banner/`, em **alta resolução**
(escala de dispositivo 2):
1. Feed "Sugestões para você", com percentuais diferentes (se a 12b existir).
2. Detalhe de um projeto com as competências em comum destacadas.
3. Tela "Meus projetos" do servidor com solicitações pendentes.
4. Tela de perfil com competências.
5. Tela de login ou cadastro em tamanho de celular.

### Roteiro de demonstração
`docs/siepex/roteiro-demonstracao.md` com:
- a sequência de passos para uma demonstração de 3 a 5 minutos, com as contas a usar;
- o que fazer se algo falhar (ter uma segunda aba já logada, por exemplo);
- a lista de verificação antes de sair de casa: Docker de pé, banco carregado, API no
  perfil `dev`, frontend rodando, Mailpit aberto, **tudo funcionando sem internet**.

### Sem internet
Confirme que a demonstração inteira funciona **com a internet desligada**: imagens Docker
já baixadas, dependências instaladas, nenhuma fonte ou recurso externo carregado pelo
frontend. Liste no relatório qualquer coisa que dependa de rede.

## Testes obrigatórios
- O carregador se recusa a rodar sem o perfil `dev` e quando o banco já tem contas.
- A senha de demonstração não aparece em nenhum arquivo do repositório.

## Critério de pronto
Banco recriado e carregado, demonstração completa funcionando offline, prints em alta
resolução e roteiro escrito.

**Mensagem de commit:** `Dados de demonstracao, prints e roteiro do SIEPEX`
