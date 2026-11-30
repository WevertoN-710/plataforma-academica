# web — Rede Acadêmica Colaborativa

Frontend da plataforma (React, TypeScript, Vite). Fala com a API em `apps/api` pelo
proxy do Vite (`/api` → `http://localhost:8080`). A sessão vive em cookie `HttpOnly`;
o cliente só envia o `X-XSRF-TOKEN` lido do cookie `XSRF-TOKEN`.

## Como rodar

```bash
docker compose up -d                                  # na raiz: PostgreSQL e Mailpit
cd apps/api && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
cd apps/web && npm install && npm run dev             # http://localhost:5173
```

Os e-mails de ativação e recuperação aparecem no Mailpit: http://localhost:8025.

**Lembrete:** a API precisa estar no perfil `dev`. Sem ele, o cookie de sessão é
`Secure` e o navegador não o guarda em `http://localhost`, e o login parece não funcionar.
Nunca ative o perfil `dev` em ambiente publicado.

## Como testar

```bash
npm run lint    # inclui a regra que proíbe dangerouslySetInnerHTML
npm test        # Vitest + Testing Library (jsdom)
npm run build   # checagem de tipos e build de produção
```
