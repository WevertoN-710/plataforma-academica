# II SIEPEX — preparação da demonstração

Tudo roda no computador da apresentação, sem internet. O roteiro da apresentação está em
[`roteiro-demonstracao.md`](roteiro-demonstracao.md), e os prints do banner estão em
[`prints/banner/`](prints/banner/).

## Recriar o banco e carregar os dados de demonstração

**Atenção:** recriar o banco apaga todos os dados locais, inclusive a trilha de auditoria.

Os comandos abaixo são para o PowerShell, a partir da raiz do repositório.

1. Suba o Docker e confira que nada está usando o banco. Encerre a API, se estiver rodando.

   ```powershell
   docker compose up -d
   ```

2. Recrie o banco `plataforma`. O volume e o Mailpit continuam como estão.

   ```powershell
   docker compose exec -T db psql -U plataforma -d postgres -c "DROP DATABASE plataforma WITH (FORCE)" -c "CREATE DATABASE plataforma OWNER plataforma"
   ```

3. Carregue os dados. A senha de demonstração vai **só** na variável de ambiente
   `DEMO_SENHA`. Ela nunca é escrita em arquivo. Com `Read-Host`, a senha também não fica
   no histórico do PowerShell.

   ```powershell
   $env:DEMO_SENHA = Read-Host 'Senha de demonstração'
   cd apps/api
   ./mvnw spring-boot:run "-Dspring-boot.run.profiles=demo,dev"
   ```

   Espere a linha `Carga de demonstração concluída: 3 servidores, 6 alunos, 7 projetos,
   7 solicitações.` e encerre com `Ctrl+C`.

4. Apague a variável e suba a API normalmente, **só com o perfil `dev`**:

   ```powershell
   Remove-Item Env:DEMO_SENHA
   ./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```

5. Em outro terminal, suba o frontend:

   ```powershell
   cd apps/web
   npm run dev
   ```

   Abra `http://localhost:5173`.

### Quando a carga se recusa a rodar

A carga só existe com os perfis `demo` e `dev` ativos juntos: com `demo` sozinho, a
aplicação sobe normalmente e **não carrega nada**. Com os dois perfis, a carga impede a
aplicação de subir, sem gravar nada, quando:

- a variável `DEMO_SENHA` não está definida;
- o banco já tem contas. Nesse caso, recrie o banco (passo 2).

A senha passa pela mesma política das outras contas: de 12 a 128 caracteres, fora da lista
de senhas comuns, sem a matrícula e sem pedaços do e-mail (como `demo`, `prof`,
`computacao`).

## Contas de demonstração

Todas usam a mesma senha de demonstração, que não está escrita aqui. Nomes, e-mails e
matrículas são fictícios.

| Conta | Login | Papel na demonstração |
|---|---|---|
| Profa. Helena Vasconcelos | `demo.prof.computacao@ifpa.edu.br` | Servidora com 2 solicitações pendentes (aplicativo da feira) e equipe formada (previsão do rio) |
| Prof. Raimundo Tavares | `demo.prof.agrarias@ifpa.edu.br` | Servidor de Ciências Agrárias |
| Profa. Iracema Duarte | `demo.prof.biologia@ifpa.edu.br` | Servidora que **aceita a Luana ao vivo** (projeto da água) |
| Luana Cardoso | `202438390001` | Aluna **para solicitar ao vivo**: feed com 100%, 33%, 29% e 25% |
| Ana Beatriz Moraes | `202438390002` | Aluna já aceita na equipe da previsão do rio |
| Caio Lobato | `202438390003` | Aluno com solicitação pendente |
| Joana Siqueira | `202438390004` | Aluna com 2 solicitações pendentes |
| Mateus Pantoja | `202438390005` | Aluno com uma solicitação recusada |
| Davi Monteiro | `202438390006` | Aluno com 2 solicitações pendentes |

Projetos: 7, de pesquisa e de extensão, com vagas de 2 a 4. O projeto "Educação ambiental
nas escolas ribeirinhas" está encerrado.

## O que precisa estar no computador antes (sem internet)

- Imagens Docker já baixadas: `postgres:17` e `axllent/mailpit`.
- Dependências do Maven no repositório local (`~/.m2`), incluindo o próprio Maven do
  wrapper. Confira com `./mvnw -o -q -DskipTests compile` em `apps/api`.
- `node_modules` instalado em `apps/web` (`npm install` feito antes, com internet).
- O frontend não carrega fontes, scripts nem imagens de fora: tudo vem do `localhost`.
